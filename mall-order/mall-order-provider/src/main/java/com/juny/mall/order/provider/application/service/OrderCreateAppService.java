package com.juny.mall.order.provider.application.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.comm.id.SnowflakeIdGenerator;
import com.juny.mall.order.api.dto.response.OrderDetailResponse;
import com.juny.mall.order.provider.application.assembler.OrderAssembler;
import com.juny.mall.order.provider.application.command.CreateOrderCommand;
import com.juny.mall.order.provider.application.port.AddressPort;
import com.juny.mall.order.provider.application.port.InventoryPort;
import com.juny.mall.order.provider.application.port.OrderEventPublisher;
import com.juny.mall.order.provider.application.port.OrderNoPort;
import com.juny.mall.order.provider.application.port.ProductQueryPort;
import com.juny.mall.order.provider.domain.model.aggregate.Order;
import com.juny.mall.order.provider.domain.model.aggregate.OrderItem;
import com.juny.mall.order.provider.domain.model.valueobject.Money;
import com.juny.mall.order.provider.domain.model.valueobject.OrderNo;
import com.juny.mall.order.provider.domain.model.valueobject.ReceiverInfo;
import com.juny.mall.order.provider.domain.repository.OrderRepository;
import com.juny.mall.order.provider.exception.OrderErrorCode;
import com.juny.mall.order.provider.infrastructure.persistence.repository.OrderFlowRecorder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 订单创建用例。
 * <p>
 * <b>核心链路</b>：
 * <ol>
 *     <li>幂等检查：userId + idempotencyKey 已存在直接返回</li>
 *     <li>查收货地址、查商品信息快照</li>
 *     <li>加行锁锁定库存（调 inventory-service，同步 ）</li>
 *     <li>本地事务：插入主表 + 明细表</li>
 *     <li>afterCommit：发 OrderCreatedEvent (通知履约/积分等旁路)</li>
 * </ol>
 * <b>库存锁定与订单插入顺序</b>：先锁定库存再插订单——
 * 库存不足立即失败，不产生脏订单。若订单插入失败（如 order_no 冲突），
 * 在 catch 中释放已锁定的库存。
 * <b>幂等</b>：库存锁定的幂等键为 {@code orderId}（雪花 ID 在订单创建前生成），
 * 重复的 lockStock 调用不会重复扣减。
 * <b>超时取消</b>：创建成功后延迟消息（30 分钟），到期未支付自动取消。
 * <p>
 * Created by jun.Y on 2026/12/24
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderCreateAppService {

    private final OrderRepository orderRepository;
    private final InventoryPort inventoryPort;
    private final AddressPort addressPort;
    private final ProductQueryPort productQueryPort;
    private final OrderNoPort orderNoGenerator;
    private final SnowflakeIdGenerator idGen;
    private final OrderFlowRecorder flowRecorder;
    private final OrderEventPublisher eventPublisher;
    private final Clock clock;


    /**
     * 支付超时分钟数，与延迟取消消息使用同一配置。
     */
    @Value("${mall.order.pay-timeout-minutes:30}")
    private long payTimeoutMinutes;

    /**
     * 显式使用 READ_COMMITTED：并发创建命中唯一键后，catch 中要在同一事务内重读
     * 获胜事务已提交的订单。MySQL 默认 REPEATABLE-READ 的读视图在方法内首次 SELECT
     * （开头的幂等检查）时建立，会读不到并发事务刚提交的行，使并发幂等兜底失效。
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public OrderDetailResponse createOrder(CreateOrderCommand cmd) {
        // 1. 幂等检查
        Optional<Order> existing = orderRepository.findByUserIdAndIdempotencyKey(
                cmd.userId(), cmd.idempotencyKey());
        if (existing.isPresent()) {
            log.info("order create idempotent hit, userId={}, key={}",
                    cmd.userId(), cmd.idempotencyKey());
            return OrderAssembler.INSTANCE.toDetailResponse(existing.get());
        }

        // 2. 校验收货地址
        ReceiverInfo receiver = addressPort.getReceiverInfo(
                cmd.userId(), cmd.addressId());
        if (receiver == null) {
            throw new BizException(OrderErrorCode.ADDRESS_INVALID);
        }

        // 3. 预分配 orderId 和 orderNo：orderId 作为库存锁定的幂等键
        Long orderId = idGen.nextId();
        String orderNo = orderNoGenerator.nextOrderNo();

        // 4. 查商品信息，构建订单明细快照
        List<OrderItem> items = new ArrayList<>(cmd.lines().size());
        for (CreateOrderCommand.OrderLine line : cmd.lines()) {
            ProductQueryPort.ProductSkuSnapshot sku = productQueryPort.getSku(line.skuId());
            if (sku == null) {
                throw new BizException(OrderErrorCode.SKU_NOT_FOUND);
            }
            items.add(OrderItem.create(
                    idGen.nextId(), sku.skuId(), sku.skuName(),
                    sku.skuImage(), sku.attributes(),
                    Money.of(sku.price()), line.quantity()));
        }

        // 5. 锁定库存（同步 Dubbo）
        // 任意 SKU 锁定失败立即抛出，已锁定的需补偿释放
        List<OrderItem> lockedItems = new ArrayList<>(items.size());
        try {
            for (OrderItem item : items) {
                inventoryPort.lockStock(
                        item.getSkuId(), item.getQuantity(), orderId);
                lockedItems.add(item);
            }
        }catch (Exception e) {
            // 锁定失败：释放已锁定的 SKU，然后抛出
            releaseLockedStock(lockedItems, orderId, "lock failed");
            throw e;
        }

        // 6. 构建聚合根并落库（时间统一取自注入的 Clock，避免依赖 JVM 默认时区）
        LocalDateTime payDeadline = LocalDateTime.now(clock)
                .plusMinutes(payTimeoutMinutes);
        Order order = Order.create(
                cmd.userId(), cmd.idempotencyKey(), new OrderNo(orderNo),
                items, Money.zero(), Money.zero(), receiver,
                cmd.remark(), payDeadline);
        order.assignId(orderId);

        try {
            orderRepository.add(order);
        } catch (DuplicateKeyException e) {
            // 并发幂等命中：另一个请求已用同一 userId + idempotencyKey 创建订单
            log.info("order create concurrent idempotent hit, userId={}, key={}",
                    cmd.userId(), cmd.idempotencyKey());
            releaseLockedStock(items, orderId, "concurrent idempotent hit");
            Order existingOrder = orderRepository.findByUserIdAndIdempotencyKey(cmd.userId(), cmd.idempotencyKey())
                    .orElseThrow(() -> new SystemException(
                            OrderErrorCode.ORDER_DB_ERROR));
            return OrderAssembler.INSTANCE.toDetailResponse(existingOrder);
        } catch (Exception e) {
            // 订单插入失败：释放已锁定的库存后重新抛出
            log.error("order persist failed, orderId={}, orderNo={}",
                    orderId, orderNo, e);
            releaseLockedStock(items, orderId, "order persist failed");
            throw new SystemException(OrderErrorCode.ORDER_DB_ERROR, e);
        }

        // 7. 写操作流水：CREATE，fromStatus=null，toStatus=PENDING_PAYMENT。
        // 流水与订单在同一事务；若流水写入失败，异常会回滚订单插入，
        // 这里必须同步补偿释放已锁定库存——否则订单不存在、延迟消息也未发送，
        // 锁定的库存没有任何超时取消路径兜底。
        try {
            flowRecorder.record(
                    order.getId(),
                    order.getOrderNo().value(),
                    "CREATE",
                    null,
                    "PENDING_PAYMENT",
                    cmd.idempotencyKey(),
                    cmd.userId(),
                    null);
        } catch (Exception e) {
            log.error("order flow record failed, orderId={}, orderNo={}",
                    orderId, orderNo, e);
            releaseLockedStock(items, orderId, "flow record failed");
            throw new SystemException(OrderErrorCode.ORDER_DB_ERROR, e);
        }

        // 8. 发事件： afterCommit 发送OrderCreatedEvent + 30 分钟 延迟取消消息
        eventPublisher.publishOrderCreated(order);

        log.info("order created, orderId={}, orderNo={}, userId={}, itemCount={}, payAmount={}",
                order.getId(), order.getOrderNo().value(), order.getUserId(),
                order.getItems().size(), order.getPayAmount().amount());

        return OrderAssembler.INSTANCE.toDetailResponse(order);
    }

    /**
     * 补偿释放：订单创建失败时释放已锁定的库存
     */
    private void releaseLockedStock(List<OrderItem> items, Long orderId, String reason) {
        for (OrderItem item : items) {
            try {
                inventoryPort.releaseStock(
                        item.getSkuId(), item.getQuantity(), orderId);
            } catch (Exception e) {
                log.error("compensate release stock failed, orderId={}, skuId={}, " +
                                "qty={}, reason={}",
                        orderId, item.getSkuId(), item.getQuantity(), reason, e);
                // 记录日志，由对账任务兜底
            }
        }
    }
}
