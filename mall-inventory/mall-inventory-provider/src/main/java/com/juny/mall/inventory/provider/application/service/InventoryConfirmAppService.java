package com.juny.mall.inventory.provider.application.service;


import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.comm.id.SnowflakeIdGenerator;
import com.juny.mall.inventory.api.dto.request.ConfirmStockRequest;
import com.juny.mall.inventory.api.dto.response.StockOperationResponse;
import com.juny.mall.inventory.api.enums.InventoryErrorCode;
import com.juny.mall.inventory.provider.domain.exception.InventoryDomainException;
import com.juny.mall.inventory.provider.domain.model.aggregate.Inventory;
import com.juny.mall.inventory.provider.domain.model.enums.StockOperationType;
import com.juny.mall.inventory.provider.domain.model.valueobject.SkuId;
import com.juny.mall.inventory.provider.infrastructure.mq.producer.InventoryEventPublisher;
import com.juny.mall.inventory.provider.infrastructure.persistence.mapper.InventoryFlowMapper;
import com.juny.mall.inventory.provider.infrastructure.persistence.po.InventoryFlowPO;
import com.juny.mall.inventory.provider.domain.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * 库存确认扣减用例（支付成功后调用）。
 * <p>
 * <b>状态流转</b>：{@code locked_stock → sold_stock}，{@code available_stock} 不变。
 * 锁定库存转为已售库存，不再归还到可售——这是订单支付成功后库存的终态。
 * <p>
 * <b>幂等</b>：
 * <ul>
 *   <li>快速检查：{@code flowMapper.countByOrderAndOperation} 按
 *       {@code orderId + skuId + operationType=CONFIRM} 判断是否已执行过</li>
 *   <li>幂等命中返回当前库存快照，{@code idempotentHit=true}，不重复扣减</li>
 * </ul>
 * <b>锁定库存不足</b>：{@code locked_stock < quantity} 时抛
 * {@code INVENTORY_LOCK_INSUFFICIENT}（207003）——通常意味着订单支付前库存已被异常释放
 * （如超时取消后又收到支付回调），需要人工排查。
 * <p>
 * <b>事件</b>：{@code available_stock} 不变，但仍发库存变更事件——
 * 消费端的 {@code updateStockIfNewer} 按版本号判断，即使库存值不变，
 * 版本递增也会触发消费端更新 {@code t_sku.stock_version}，
 * 保证 {@code t_sku.stock_version} 与 {@code t_inventory.version} 同步。
 * <p>
 * <b>低库存告警</b>：confirm 不改变 {@code available_stock}，不会新触发低库存告警。
 * 但仍调用 {@code publishLowStockAlertIfNeeded}——如果该 SKU 之前已低于阈值，
 * 消费端的告警状态表去重会抑制重复通知，调用是幂等的。
 * <p>
 * <b>事务边界</b>：由本方法声明，仓储的 {@code update} 加入此事务。
 * {@code SELECT FOR UPDATE} 行锁在事务期间持有。
 * Created by jun.Y on 2026/12/18
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryConfirmAppService {

    private final InventoryRepository inventoryRepository;
    private final InventoryFlowMapper flowMapper;
    private final InventoryEventPublisher eventPublisher;
    private final SnowflakeIdGenerator idGen;
    private final Clock clock;

    /**
     * 确认扣减库存：locked → sold。
     *
     * @param request 确认请求，含 skuId、quantity、orderId、warehouseId
     * @return 确认后的库存快照，{@code idempotentHit} 标记是否幂等命中
     * @throws BizException 库存不存在（207001）、锁定库存不足（207003）
     */
    @Transactional(rollbackFor = Exception.class)
    public StockOperationResponse confirm(ConfirmStockRequest request) {
        // ① 幂等检查：同一 orderId + skuId 的 CONFIRM 操作是否已执行过
        if (flowMapper.countByOrderAndOperation(
                request.orderId(), request.skuId(),
                StockOperationType.CONFIRM.name()) > 0) {
            Inventory inv = inventoryRepository.findBySkuId(
                            new SkuId(request.skuId()), request.warehouseId())
                    .orElseThrow(() -> new SystemException(
                            InventoryErrorCode.INVENTORY_DB_ERROR));
            log.info("confirm idempotent hit, orderId={}, skuId={}",
                    request.orderId(), request.skuId());
            return new StockOperationResponse(
                    inv.getSkuId().value(), inv.getAvailableStock(),
                    inv.getLockedStock(), inv.getSoldStock(), true);
        }

        // ② 加行锁查询库存——SELECT FOR UPDATE，行锁持有到事务提交
        Inventory inv = inventoryRepository.findBySkuIdForUpdate(
                        new SkuId(request.skuId()), request.warehouseId())
                .orElseThrow(() -> new BizException(
                        InventoryErrorCode.INVENTORY_NOT_FOUND));

        // ③ 领域层扣减：locked → sold，锁定库存不足抛异常
        try {
            inv.confirm(request.quantity());
        } catch (InventoryDomainException e) {
            log.warn("confirm failed, skuId={}, orderId={}, qty={}, "
                            + "locked={}, msg={}",
                    request.skuId(), request.orderId(), request.quantity(),
                    inv.getLockedStock(), e.getMessage());
            throw new BizException(
                    InventoryErrorCode.INVENTORY_LOCK_INSUFFICIENT);
        }

        // ④ 更新库存（仓储内部会 incrementVersion）
        inventoryRepository.update(inv);

        // ⑤ 写流水
        writeFlow(inv, request);

        // ⑥ 发库存变更事件（available_stock 不变，但 version 递增，
        //    消费端更新 t_sku.stock_version 与 t_inventory.version 保持同步）
        eventPublisher.publishInventoryChanged(
                request.skuId(), inv.getAvailableStock(), inv.getVersion());

        // ⑦ 低库存告警检查（available 不变，不会新触发告警；
        //    消费端状态表去重，调用幂等）
        eventPublisher.publishLowStockAlertIfNeeded(
                request.skuId(), request.warehouseId(),
                inv.getAvailableStock(), null);

        log.info("stock confirmed, skuId={}, orderId={}, qty={}, "
                        + "available={}, locked={}, sold={}, version={}",
                request.skuId(), request.orderId(), request.quantity(),
                inv.getAvailableStock(), inv.getLockedStock(),
                inv.getSoldStock(), inv.getVersion());

        return new StockOperationResponse(
                inv.getSkuId().value(), inv.getAvailableStock(),
                inv.getLockedStock(), inv.getSoldStock(), false);
    }

    /**
     * 写入库存流水。
     * 自动流程的流水：orderId 有值，reason/operatorId/idempotencyKey 为 null。
     */
    private void writeFlow(Inventory inv, ConfirmStockRequest request) {
        InventoryFlowPO flow = new InventoryFlowPO();
        flow.setId(idGen.nextId());
        flow.setInventoryId(inv.getId());
        flow.setSkuId(request.skuId());
        flow.setOperationType(StockOperationType.CONFIRM.name());
        flow.setQuantity(request.quantity());
        flow.setOrderId(request.orderId());
        flow.setTraceId(MDC.get(AuthConstants.MDC_TRACE_ID));
        flow.setCreatedAt(LocalDateTime.now(clock));
        flowMapper.insert(flow);
    }
}
