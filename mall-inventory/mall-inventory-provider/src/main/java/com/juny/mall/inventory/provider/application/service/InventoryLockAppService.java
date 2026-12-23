package com.juny.mall.inventory.provider.application.service;


import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.id.SnowflakeIdGenerator;
import com.juny.mall.inventory.api.dto.request.LockStockRequest;
import com.juny.mall.inventory.api.dto.response.StockOperationResponse;
import com.juny.mall.inventory.api.enums.InventoryErrorCode;
import com.juny.mall.inventory.provider.domain.exception.InventoryDomainException;
import com.juny.mall.inventory.provider.domain.model.aggregate.Inventory;
import com.juny.mall.inventory.provider.domain.model.enums.StockOperationType;
import com.juny.mall.inventory.provider.domain.model.valueobject.SkuId;
import com.juny.mall.inventory.provider.infrastructure.mq.producer.InventoryEventPublisher;
import com.juny.mall.inventory.provider.infrastructure.mq.producer.LowStockAlertPublisher;
import com.juny.mall.inventory.provider.infrastructure.persistence.mapper.InventoryFlowMapper;
import com.juny.mall.inventory.provider.infrastructure.persistence.po.InventoryFlowPO;
import com.juny.mall.inventory.provider.domain.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryLockAppService {

    private final InventoryRepository inventoryRepository;
    private final InventoryFlowMapper flowMapper;
    private final InventoryEventPublisher inventoryEventPublisher;
    private final LowStockAlertPublisher lowStockAlertPublisher;
    private final SnowflakeIdGenerator idGen;

    /**
     * 锁定库存。事务边界在本方法，仓储的 SELECT FOR UPDATE 行锁在事务期间持有。
     */
    @Transactional(rollbackFor = Exception.class)
    public StockOperationResponse lock(LockStockRequest request) {
        // 1. 先锁库存行，串行化同一 SKU + 仓库的订单操作
        Inventory inv = inventoryRepository.findBySkuIdForUpdate(
                        new SkuId(request.skuId()), request.warehouseId())
                .orElseThrow(() ->
                        new BizException(InventoryErrorCode.INVENTORY_NOT_FOUND));

        // 2. 持有行锁后当前读检查幂等，避免并发请求在加锁前同时通过检查
        if (flowMapper.selectOrderOperationIdForUpdate(
                request.orderId(), inv.getId(), StockOperationType.LOCK.name()) != null) {
            log.info("lock idempotent hit, orderId={}, skuId={}",
                    request.orderId(), request.skuId());
            return new StockOperationResponse(
                    inv.getSkuId().value(),
                    inv.getAvailableStock(),
                    inv.getLockedStock(),
                    inv.getSoldStock(), true);
        }

        // 3. 领域层扣减
        try {
            inv.lock(request.quantity());
        } catch (InventoryDomainException e) {
            log.warn("lock failed, skuId={}, orderId={}, msg={}",
                    request.skuId(), request.orderId(), e.getMessage());
            throw new BizException(InventoryErrorCode.INVENTORY_INSUFFICIENT);
        }

        // 4. 持久化 + 写流水
        inventoryRepository.update(inv);
        writeFlow(inv.getId(), request.skuId(), StockOperationType.LOCK,
                request.quantity(), request.orderId());

        // 5. 发事件（afterCommit）
        inventoryEventPublisher.publishInventoryChanged(
                request.skuId(), inv.getAvailableStock(),inv.getVersion());

        // 6. 低库存检查
        lowStockAlertPublisher.checkAndPublish(
                request.skuId(), request.warehouseId(), inv.getAvailableStock());

        log.info("stock locked, skuId={}, orderId={}, qty={}, remaining={}",
                request.skuId(), request.orderId(), request.quantity(),
                inv.getAvailableStock());

        return new StockOperationResponse(
                inv.getSkuId().value(), inv.getAvailableStock(),
                inv.getLockedStock(), inv.getSoldStock(), false);
    }

    private void writeFlow(Long inventoryId, Long skuId, StockOperationType type,
                           Integer quantity, Long orderId) {
        InventoryFlowPO flow = new InventoryFlowPO();
        flow.setId(idGen.nextId());
        flow.setInventoryId(inventoryId);
        flow.setSkuId(skuId);
        flow.setOperationType(type.name());
        flow.setQuantity(quantity);
        flow.setOrderId(orderId);
        flow.setTraceId(MDC.get(AuthConstants.MDC_TRACE_ID));
        flowMapper.insert(flow);
    }
}
