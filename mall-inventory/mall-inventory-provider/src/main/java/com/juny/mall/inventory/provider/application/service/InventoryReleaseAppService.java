package com.juny.mall.inventory.provider.application.service;


import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.id.SnowflakeIdGenerator;
import com.juny.mall.inventory.api.dto.request.ReleaseStockRequest;
import com.juny.mall.inventory.api.dto.response.StockOperationResponse;
import com.juny.mall.inventory.provider.domain.exception.InventoryDomainException;
import com.juny.mall.inventory.provider.domain.model.aggregate.Inventory;
import com.juny.mall.inventory.provider.domain.model.enums.StockOperationType;
import com.juny.mall.inventory.provider.domain.model.valueobject.SkuId;
import com.juny.mall.inventory.provider.infrastructure.mq.producer.InventoryEventPublisher;
import com.juny.mall.inventory.provider.infrastructure.persistence.mapper.InventoryFlowMapper;
import com.juny.mall.inventory.provider.infrastructure.persistence.po.InventoryFlowPO;
import com.juny.mall.inventory.provider.domain.repository.InventoryRepository;
import com.juny.mall.inventory.api.enums.InventoryErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryReleaseAppService {

    private final InventoryRepository inventoryRepository;
    private final InventoryFlowMapper flowMapper;
    private final InventoryEventPublisher eventPublisher;
    private final SnowflakeIdGenerator idGen;

    @Transactional(rollbackFor = Exception.class)
    public StockOperationResponse release(ReleaseStockRequest request) {
        Inventory inv = inventoryRepository.findBySkuIdForUpdate(
                        new SkuId(request.skuId()), request.warehouseId())
                .orElseThrow(() ->
                        new BizException(InventoryErrorCode.INVENTORY_NOT_FOUND));

        if (flowMapper.selectOrderOperationIdForUpdate(
                request.orderId(), inv.getId(), StockOperationType.RELEASE.name()) != null) {
            return new StockOperationResponse(
                    inv.getSkuId().value(), inv.getAvailableStock(),
                    inv.getLockedStock(), inv.getSoldStock(), true);
        }

        try {
            inv.release(request.quantity());
        } catch (InventoryDomainException e) {
            log.warn("release failed, skuId={}, orderId={}, msg={}",
                    request.skuId(), request.orderId(), e.getMessage());
            throw new BizException(InventoryErrorCode.INVENTORY_LOCK_INSUFFICIENT);
        }

        inventoryRepository.update(inv);
        writeFlow(inv.getId(), request.skuId(), StockOperationType.RELEASE,
                request.quantity(), request.orderId());
        eventPublisher.publishInventoryChanged(
                request.skuId(), inv.getAvailableStock(), inv.getVersion());

        log.info("stock released, skuId={}, orderId={}, qty={}, available={}",
                request.skuId(), request.orderId(), request.quantity(),
                inv.getAvailableStock());

        return new StockOperationResponse(
                inv.getSkuId().value(), inv.getAvailableStock(),
                inv.getLockedStock(), inv.getSoldStock(), false);
    }

    private void writeFlow(Long inventoryId, Long skuId, StockOperationType type,
                           int quantity, Long orderId) {
        InventoryFlowPO flow = new InventoryFlowPO();
        flow.setId(idGen.nextId());
        flow.setInventoryId(inventoryId);
        flow.setSkuId(skuId);
        flow.setOperationType(type.name());
        flow.setQuantity(quantity);
        flow.setOrderId(orderId);
        flow.setTraceId(MDC.get(AuthConstants.MDC_TRACE_ID));
        flow.setCreatedAt(LocalDateTime.now());
        flowMapper.insert(flow);
    }
}
