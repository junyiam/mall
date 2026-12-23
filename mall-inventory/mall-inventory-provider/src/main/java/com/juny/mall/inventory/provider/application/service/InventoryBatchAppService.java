package com.juny.mall.inventory.provider.application.service;

import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.id.SnowflakeIdGenerator;
import com.juny.mall.inventory.api.dto.request.BatchGetInventorySnapshotRequest;
import com.juny.mall.inventory.api.dto.request.BatchUpdateInventoryRequest;
import com.juny.mall.inventory.api.dto.request.BatchUpdateInventoryRequest.InventoryUpdateItem;
import com.juny.mall.inventory.api.dto.response.BatchGetInventorySnapshotResponse;
import com.juny.mall.inventory.api.dto.response.BatchGetInventorySnapshotResponse.InventorySnapshotItem;
import com.juny.mall.inventory.api.dto.response.BatchUpdateInventoryResponse;
import com.juny.mall.inventory.api.dto.response.BatchUpdateInventoryResponse.ItemResult;
import com.juny.mall.inventory.api.enums.InventoryErrorCode;
import com.juny.mall.inventory.provider.domain.model.aggregate.Inventory;
import com.juny.mall.inventory.provider.domain.model.enums.StockOperationType;
import com.juny.mall.inventory.provider.domain.model.valueobject.SkuId;
import com.juny.mall.inventory.provider.domain.repository.InventoryRepository;
import com.juny.mall.inventory.provider.infrastructure.mq.producer.InventoryEventPublisher;
import com.juny.mall.inventory.provider.infrastructure.persistence.mapper.InventoryFlowMapper;
import com.juny.mall.inventory.provider.infrastructure.persistence.mapper.InventoryMapper;
import com.juny.mall.inventory.provider.infrastructure.persistence.po.InventoryFlowPO;
import com.juny.mall.inventory.provider.infrastructure.persistence.po.InventoryPO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 批量查询与更新库存。
 * <p>
 * <b>查询</b>：按 skuIds 批量查库存快照（含 SKU 级预警值），用于后台 SKU 列表展示。
 * 不存在的 SKU 返回 availableStock=0，预警值返回全局默认值，不抛异常。
 * <p>
 * <b>批量更新</b>：
 * <ul>
 *   <li>每个 SKU 独立处理，部分失败不中断其他 SKU——"尽力而为"的批量语义，
 *       运营根据返回的 results 逐项排查</li>
 *   <li>库存变更走领域聚合（{@code inv.setAvailable}）→ 仓储 update（带乐观锁）→
 *       写流水 → 发库存变更事件 + 低库存告警检查</li>
 *   <li>预警值变更直接 SQL 更新（{@code updateThreshold}）——配置变更非数量变更，
 *       不写流水、不发事件、不消耗乐观锁版本</li>
 *   <li>幂等键 {@code {batchIdempotencyKey}-{skuId}} 写入流水表唯一索引，防重复提交</li>
 * </ul>
 * <b>上限保护</b>：
 * <ul>
 *   <li>查询 skuIds 不超过 {@code MAX_QUERY_SIZE=200}——IN 查询参数过多会拖慢 SQL</li>
 *   <li>更新 items 不超过 {@code MAX_BATCH_SIZE=100}——单事务锁持有时间可控</li>
 * </ul>
 * <b>大促开关</b>：{@code mall.inventory.manual-adjust-enabled=false} 时拒绝批量更新，
 * 避免大促期间手动改库存破坏活动的库存承诺。
 * <p>
 * <b>事务边界</b>：整个批量更新在一个事务内——但不回滚已成功的 SKU。
 * 单个 SKU 抛异常时 catch 后继续处理下一个，事务提交时已成功的 SKU 生效。
 * 这是有意的"尽力而为"语义，不是原子批量。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryBatchAppService {

    private static final int MAX_QUERY_SIZE = 200;
    private static final int MAX_BATCH_SIZE = 100;

    private final InventoryRepository inventoryRepository;
    private final InventoryMapper inventoryMapper;
    private final InventoryFlowMapper flowMapper;
    private final InventoryEventPublisher eventPublisher;
    private final SnowflakeIdGenerator idGen;
    private final Clock clock;

    @Value("${mall.inventory.manual-adjust-enabled:true}")
    private boolean manualAdjustEnabled;

    @Value("${mall.inventory.low-stock-threshold:10}")
    private int defaultLowStockThreshold;

    // ==================== 批量查询 ====================

    /**
     * 批量查询库存快照，含 SKU 级预警值。
     * 用于后台 SKU 列表——不存在的 SKU 返回 availableStock=0；
     * 未单独配置预警值时返回当前生效的全局默认阈值。
     *
     * @throws BizException 参数不合法（列表为空或超过上限）
     */
    public BatchGetInventorySnapshotResponse batchGetSnapshot(
            BatchGetInventorySnapshotRequest request) {
        if (request.skuIds() == null || request.skuIds().isEmpty()) {
            return new BatchGetInventorySnapshotResponse(List.of());
        }
        if (request.skuIds().size() > MAX_QUERY_SIZE) {
            log.warn("batchGetSnapshot exceeded max size, size={}, max={}",
                    request.skuIds().size(), MAX_QUERY_SIZE);
            throw new BizException(InventoryErrorCode.INVENTORY_PARAM_INVALID);
        }

        List<InventoryPO> pos = inventoryMapper.selectBySkuIds(
                request.skuIds(), request.warehouseId());
        Map<Long, InventoryPO> bySkuId = pos.stream()
                .collect(Collectors.toMap(InventoryPO::getSkuId, Function.identity()));

        // 按请求的 skuIds 顺序返回，不存在的 SKU 补默认值
        List<InventorySnapshotItem> items = request.skuIds().stream()
                .map(skuId -> {
                    InventoryPO po = bySkuId.get(skuId);
                    if (po == null) {
                        return new InventorySnapshotItem(
                                skuId, request.warehouseId(), 0, 0, 0,
                                defaultLowStockThreshold);
                    }
                    Integer effectiveThreshold = po.getLowStockThreshold() != null
                            ? po.getLowStockThreshold() : defaultLowStockThreshold;
                    return new InventorySnapshotItem(
                            skuId, po.getWarehouseId(),
                            po.getAvailableStock(), po.getLockedStock(),
                            po.getSoldStock(), effectiveThreshold);
                })
                .toList();

        return new BatchGetInventorySnapshotResponse(items);
    }

    // ==================== 批量更新 ====================

    /**
     * 批量更新库存和预警值。
     * 每个 SKU 独立处理，部分失败不中断——结果通过 results 逐项返回。
     *
     * @throws BizException 大促开关关闭、批量超限
     */
    @Transactional(rollbackFor = Exception.class)
    public BatchUpdateInventoryResponse batchUpdateInventory(
            BatchUpdateInventoryRequest request) {
        if (!manualAdjustEnabled) {
            log.warn("batchUpdateInventory rejected, manual adjust disabled");
            throw new BizException(InventoryErrorCode.INVENTORY_ADJUST_DISABLED);
        }
        if (request.items().size() > MAX_BATCH_SIZE) {
            log.warn("batchUpdateInventory exceeded max size, size={}, max={}",
                    request.items().size(), MAX_BATCH_SIZE);
            throw new BizException(InventoryErrorCode.INVENTORY_PARAM_INVALID);
        }

        List<ItemResult> results = new ArrayList<>(request.items().size());
        int successCount = 0;

        for (InventoryUpdateItem item : request.items()) {
            try {
                updateOne(item, request);
                results.add(new ItemResult(item.skuId(), true, null, null));
                successCount++;
            } catch (BizException e) {
                log.warn("batch update failed, skuId={}, code={}, msg={}",
                        item.skuId(), e.getErrorCode().getCode(), e.getMessage());
                results.add(new ItemResult(item.skuId(), false,
                        e.getErrorCode().getCode(),
                        e.getErrorCode().getMessage()));
            } catch (Exception e) {
                log.error("batch update unexpected error, skuId={}",
                        item.skuId(), e);
                results.add(new ItemResult(item.skuId(), false,
                        InventoryErrorCode.INVENTORY_DB_ERROR.getCode(),
                        InventoryErrorCode.INVENTORY_DB_ERROR.getMessage()));
            }
        }

        log.info("batch inventory update completed, total={}, success={}, fail={}",
                request.items().size(), successCount,
                request.items().size() - successCount);

        return new BatchUpdateInventoryResponse(
                request.items().size(), successCount,
                request.items().size() - successCount, results);
    }

    // ==================== 单 SKU 更新 ====================

    /**
     * 更新单个 SKU 的库存和/或预警值。
     * <p>
     * <b>执行顺序</b>（内存校验前置，数据库写后置）：
     * <ol>
     *   <li>参数校验：stock 和 lowStockThreshold 至少一个非空</li>
     *   <li>加行锁查询库存——不存在抛 207001</li>
     *   <li>库存内存校验 + 修改（{@code inv.setAvailable} 内部校验非负）</li>
     *   <li>预警值校验 + 写库（{@code updateThreshold}，不写流水）</li>
     *   <li>若库存有变更：幂等检查 → 仓储 update → 写流水 → 发事件 + 低库存告警</li>
     * </ol>
     * 任何校验失败都在第一次数据库写之前被拒绝，不产生无效 IO。
     */
    private void updateOne(InventoryUpdateItem item,
                           BatchUpdateInventoryRequest request) {
        if (item.stock() == null && item.lowStockThreshold() == null) {
            throw new BizException(InventoryErrorCode.INVENTORY_PARAM_INVALID);
        }

        // ① 加行锁查询库存
        Inventory inv = inventoryRepository.findBySkuIdForUpdate(
                        new SkuId(item.skuId()), item.warehouseId())
                .orElseThrow(() -> new BizException(
                        InventoryErrorCode.INVENTORY_NOT_FOUND));

        int beforeStock = inv.getAvailableStock();
        boolean stockChanged = false;

        // ② 库存内存校验 + 修改
        if (item.stock() != null) {
            if (item.stock() < 0) {
                throw new BizException(
                        InventoryErrorCode.INVENTORY_ADJUST_OUT_OF_RANGE);
            }
            inv.setAvailableStock(item.stock());
            stockChanged = true;
        }

        // ③ 预警值校验 + 写库（不写流水，不消耗乐观锁版本）
        if (item.lowStockThreshold() != null) {
            if (item.lowStockThreshold() < 0) {
                throw new BizException(
                        InventoryErrorCode.INVENTORY_ADJUST_OUT_OF_RANGE);
            }
            inventoryMapper.updateThreshold(
                    item.skuId(), item.warehouseId(), item.lowStockThreshold(), LocalDateTime.now(clock));
        }

        // ④ 库存变更：幂等检查 → 更新 → 写流水 → 发事件 + 告警
        if (stockChanged) {
            String skuIdempotencyKey = request.batchIdempotencyKey()
                    + "-" + item.skuId();

            // 幂等检查：流水表唯一索引，命中则本次跳过
            InventoryFlowPO existing = flowMapper.selectByIdempotencyKey(
                    skuIdempotencyKey);
            if (existing != null) {
                log.info("batch update idempotent hit, skuId={}, key={}",
                        item.skuId(), skuIdempotencyKey);
                return;
            }

            // 更新库存（仓储内部会 incrementVersion）
            inventoryRepository.update(inv);

            // 写流水（幂等键唯一索引兜底并发）
            writeFlow(inv, item.skuId(), beforeStock, request);

            // 发库存变更事件（实时同步 t_sku.stock）
            eventPublisher.publishInventoryChanged(
                    inv.getSkuId().value(), inv.getAvailableStock(),
                    inv.getVersion());

            // 低库存告警检查：本次未传预警值时读取该 SKU 已配置的阈值，
            // 不能误退化为全局默认阈值。
            Integer effectiveThreshold = item.lowStockThreshold();
            if (effectiveThreshold == null) {
                InventoryPO current = inventoryMapper.selectBySkuId(
                        item.skuId(), item.warehouseId());
                effectiveThreshold = current == null
                        ? null : current.getLowStockThreshold();
            }
            eventPublisher.publishLowStockAlertIfNeeded(
                    item.skuId(), item.warehouseId(),
                    inv.getAvailableStock(), effectiveThreshold);
        }
    }

    /**
     * 写入库存流水。
     * 幂等键唯一索引兜底并发——两个并发请求用同一幂等键时，
     * 第二个在 insert 时触发 DuplicateKeyException，事务回滚后由外层 catch 处理。
     */
    private void writeFlow(Inventory inv, Long skuId, int beforeStock,
                           BatchUpdateInventoryRequest request) {
        String skuIdempotencyKey = request.batchIdempotencyKey()
                + "-" + skuId;

        InventoryFlowPO flow = new InventoryFlowPO();
        flow.setId(idGen.nextId());
        flow.setInventoryId(inv.getId());
        flow.setSkuId(skuId);
        flow.setOperationType(StockOperationType.STOCKTAKE.name());
        flow.setQuantity(Math.abs(inv.getAvailableStock() - beforeStock));
        flow.setReason(request.reason());
        flow.setOperatorId(request.operatorId());
        flow.setIdempotencyKey(skuIdempotencyKey);
        flow.setTraceId(MDC.get(AuthConstants.MDC_TRACE_ID));
        flow.setCreatedAt(LocalDateTime.now(clock));
        flowMapper.insert(flow);
    }
}