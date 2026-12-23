package com.juny.mall.inventory.provider.application.service;


import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.id.SnowflakeIdGenerator;
import com.juny.mall.inventory.api.dto.request.InitializeStockRequest;
import com.juny.mall.inventory.provider.domain.model.aggregate.Inventory;
import com.juny.mall.inventory.provider.domain.model.enums.StockOperationType;
import com.juny.mall.inventory.provider.domain.model.valueobject.SkuId;
import com.juny.mall.inventory.provider.domain.repository.InventoryRepository;
import com.juny.mall.inventory.provider.infrastructure.mq.producer.InventoryEventPublisher;
import com.juny.mall.inventory.provider.infrastructure.persistence.mapper.InventoryFlowMapper;
import com.juny.mall.inventory.provider.infrastructure.persistence.po.InventoryFlowPO;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 库存初始化用例（商品创建 SKU 后调用）。
 * <p></p>
 * <b>幂等</b>：
 * <ul>
 *     <li>快速检查：{@code findBySkuId} 已存在则直接返回，不重置库存</li>
 *     <li>并发兜底：{@code uk_sku_warehouse(sku_id, warehouse_id)} 唯一索引，
 *     两个并发请求同时通过快速请求时，第二个在{@code add} 时触发{@code DuplicateKeyExcepiton}，捕获后按幂等返回</li>
 * </ul>
 * <b>INIT 流水</b>：首次初始化时写一条{@code INIT} 流水，记录初始库存数量。
 * 即使初始库存为 0 也写——它证明库存记录被创建，便于审计“这个 SKU 什么时候建的库存”。
 * <b>事件发布</b>：
 * <ul>
 *     <li>{@code publishInventoryChanged}：让 {@code mall-product-provider} 把
 *     {@code t_sku.stock} 同步为初始库存——商品创建时 {@code t_sku.stock} 默认 0,
 *     不通过库存服务回写永远是 0</li>
 *     <li>{@code publishLowStockAlertIfNeeded}：初始库存低于阈值时触发告警。
 *     初始化传 {@code null} 阈值，使用全局默认阈值——此时 SKU 级阈值尚未设置</li>
 * </ul>
 * <b>事务边界</b>：由本方法声明。库存记录插入、INIT 流水写入在同一事务内，
 * 事件通过 {@code afterCommit} 在事务提交后发送。
 * <b>不使用 SELECT FOR UPDATE</b>：初始化针对的是“记录不存在”的场景，
 * {@code FOR UPDATE} 锁不到不存在的行。并发控制依赖唯一索引兜底。
 * Created by jun.Y on 2026/12/18
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryInitAppService {

    private final InventoryRepository inventoryRepository;
    private final InventoryFlowMapper flowMapper;
    private final InventoryEventPublisher eventPublisher;
    private final SnowflakeIdGenerator idGen;
    private final Clock clock;

    /**
     * 初始化 SKU 库存。
     * 已存在时幂等返回，不重置库存。
     *
     * @param request 初始化请求， 含 skuId、initialStock、warehouseId
     * @throws BizException 初始库存为负数
     */
    @Transactional(rollbackFor = Exception.class)
    public void initialize(InitializeStockRequest request) {
        SkuId skuId = new SkuId(request.skuId());
        Long warehouseId = request.warehouseId();

        // 1. 快速幂等检查：已存在直接返回
        Optional<Inventory> existing = inventoryRepository.findBySkuId(skuId, request.warehouseId());
        if (existing.isPresent()) {
            log.info("inventory already initialized, skuId={}, warehouseId={}",
                    request.skuId(), request.warehouseId());
            return;
        }

        // 2. 构建库存记录：初始 avalilable=initStock，locked=0，sold=0，version=0
        Inventory inventory = Inventory.initialize(
                skuId, warehouseId, request.initialStock());

        // 3. 落库：uk_sku_warehouse 唯一索引兜底并发
        try {
            inventoryRepository.add(inventory);
        } catch (DuplicateKeyException e) {
            // 并发幂等命中：另一个请求已初始化该 SKU
            log.info("inventory init concurrent idempotent hit, skuId={}, warehouse={}",
                    request.skuId(), warehouseId);
        }

        // 4. 写 INIT 流水
        writeInitFlow(inventory, request.initialStock());


        // 5. 发库存变更事件：同步 t_sku.stock 为初始库存
        eventPublisher.publishInventoryChanged(
                request.skuId(), inventory.getAvailableStock(),
                inventory.getVersion());

        // ⑥ 低库存告警检查：初始库存低于全局阈值时告警
        // 传 null 使用全局默认阈值——SKU 级阈值尚未设置
        eventPublisher.publishLowStockAlertIfNeeded(
                request.skuId(), warehouseId,
                inventory.getAvailableStock(), null);

        log.info("inventory initialized, skuId={}, warehouseId={}, stock={}, inventoryId={}",
                request.skuId(), warehouseId, request.initialStock(), inventory.getId());
    }

    /**
     * 写入 INIT 流水。
     * 自动流程流水：operationType=INIT, quantity=initialStock,
     * orderId/reason/operatorId/idemponencyKey 均为 null。
     */
    private void writeInitFlow(Inventory inventory, Integer initialStock) {
        InventoryFlowPO flow = new InventoryFlowPO();
        flow.setId(idGen.nextId());
        flow.setInventoryId(inventory.getId());
        flow.setSkuId(inventory.getId());
        flow.setOperationType(StockOperationType.INIT.name());
        flow.setQuantity(initialStock);
        flow.setTraceId(MDC.get(AuthConstants.MDC_TRACE_ID));
        flow.setCreatedAt(LocalDateTime.now(clock));
        flowMapper.insert(flow);
    }
}
