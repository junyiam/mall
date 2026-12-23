package com.juny.mall.bff.admin.service;


import com.juny.mall.bff.admin.client.InventoryApiClient;
import com.juny.mall.bff.admin.client.ProductApiClient;
import com.juny.mall.bff.admin.dto.request.AdminBatchUpdateSkuRequest;
import com.juny.mall.bff.admin.dto.request.AdminBatchUpdateSkuRequest.AdminSkuUpdateItem;
import com.juny.mall.bff.admin.dto.response.AdminBatchUpdateSkuVO;
import com.juny.mall.bff.admin.dto.response.AdminBatchUpdateSkuVO.FieldResult;
import com.juny.mall.bff.admin.dto.response.AdminBatchUpdateSkuVO.SkuUpdateResult;
import com.juny.mall.bff.admin.dto.response.AdminSkuStockVO;
import com.juny.mall.inventory.api.dto.request.BatchUpdateInventoryRequest;
import com.juny.mall.inventory.api.dto.response.BatchGetInventorySnapshotResponse;
import com.juny.mall.inventory.api.dto.response.BatchUpdateInventoryResponse;
import com.juny.mall.product.api.dto.request.BatchUpdatePriceRequest.PriceUpdateItem;
import com.juny.mall.product.api.dto.response.BatchUpdatePriceResponse;
import com.juny.mall.product.api.dto.response.ListAdminSkusResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.juny.mall.inventory.api.dto.response.BatchGetInventorySnapshotResponse.*;

/**
 * 后台 SKU 库存管理协调服务
 * <p>
 * <b>查询</b>：调 product-service 查 SKU 基础信息，调 inventory-service 批量查库存，
 * 合并为前端弹窗展示的 6列。
 * <p>
 * <b>批量修改</b>：拆分价格和库存预警分别调用两个服务，汇总为 逐 SKU 的详细结果。
 * 价格和库存是独立维度——价格修改成功但库存失败时，价格修改不回滚，
 * 运营可只重试失败的字段。
 * Created by jun.Y on 2026/12/21
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminProductSkuService {

    private final ProductApiClient productApiClient;
    private final InventoryApiClient inventoryApiClient;

    /**
     * 查询某商品的所有 SKU 库存列表（不分页）。
     * 合并 product-service 的 SKU 基础信息和 inventory-service 的库存快照。
     */
    public List<AdminSkuStockVO> listSkus(Long productId) {
        // ① 查 SKU 基础信息
        ListAdminSkusResponse productResp =
                productApiClient.listAdminSkus(productId);
        if (productResp.skus().isEmpty()) {
            return List.of();
        }

        // ② 批量查库存
        List<Long> skuIds = productResp.skus().stream()
                .map(ListAdminSkusResponse.AdminSkuItem::skuId)
                .toList();
        BatchGetInventorySnapshotResponse invResp =
                inventoryApiClient.batchGetSnapshot(skuIds, 0L);
        Map<Long, InventorySnapshotItem> invMap = invResp.items().stream()
                .collect(Collectors.toMap(
                        InventorySnapshotItem::skuId, Function.identity()));

        // ③ 合并返回
        return productResp.skus().stream()
                .map(sku -> {
                    InventorySnapshotItem inv = invMap.get(sku.skuId());
                    int stock = inv == null ? 0 : inv.availableStock();
                    Integer threshold = inv == null
                            ? null : inv.lowStockThreshold();
                    return new AdminSkuStockVO(
                            sku.skuId(), sku.skuCode(), sku.skuName(),
                            sku.attributes(), sku.price(),
                            stock, threshold);
                })
                .toList();
    }

    /**
     * 批量修改 SKU 价格、库存、预警值。
     * 拆分价格和库存预警分别调用，汇总结果返回。
     */
    public AdminBatchUpdateSkuVO batchUpdate(AdminBatchUpdateSkuRequest request) {
        // ① 拆分：价格 part（price/marketPrice）和库存 part（stock/threshold）
        List<PriceUpdateItem> priceItems = request.items().stream()
                .filter(i -> i.price() != null || i.marketPrice() != null)
                .map(i -> new PriceUpdateItem(
                        i.skuId(), i.price(), i.marketPrice()))
                .toList();

        List<BatchUpdateInventoryRequest.InventoryUpdateItem> inventoryItems = request.items().stream()
                .filter(i -> i.stock() != null || i.lowStockThreshold() != null)
                .map(i -> new BatchUpdateInventoryRequest.InventoryUpdateItem(
                        i.skuId(), 0L, i.stock(), i.lowStockThreshold()))
                .toList();

        // ② 调 product-service 改价格
        Map<Long, BatchUpdatePriceResponse.ItemResult> priceResults =
                new HashMap<>();
        if (!priceItems.isEmpty()) {
            BatchUpdatePriceResponse priceResp =
                    productApiClient.batchUpdatePrice(
                            request.productId(), priceItems);
            priceResp.results().forEach(r -> priceResults.put(r.skuId(), r));
        }

        // ③ 调 inventory-service 改库存和预警值
        Map<Long, BatchUpdateInventoryResponse.ItemResult> invResults =
                new HashMap<>();
        if (!inventoryItems.isEmpty()) {
            BatchUpdateInventoryResponse invResp =
                    inventoryApiClient.batchUpdateInventory(
                            inventoryItems, request.batchIdempotencyKey(),
                            request.reason());
            invResp.results().forEach(r -> invResults.put(r.skuId(), r));
        }

        // ④ 汇总：逐 SKU 区分三个字段的成功失败
        List<SkuUpdateResult> results = new ArrayList<>();
        int fullySuccess = 0;
        int partialFail = 0;

        for (AdminSkuUpdateItem item : request.items()) {
            FieldResult priceR = buildPriceResult(item, priceResults);
            FieldResult stockR = buildInventoryResult(item, invResults, true);
            FieldResult thresholdR = buildInventoryResult(item, invResults, false);

            boolean allSuccess = priceR.success()
                    && stockR.success()
                    && thresholdR.success();

            if (allSuccess) fullySuccess++;
            else partialFail++;

            results.add(new SkuUpdateResult(
                    item.skuId(), allSuccess, priceR, stockR, thresholdR));
        }

        log.info("batch sku update completed, productId={}, total={}, "
                        + "fullySuccess={}, partialFail={}",
                request.productId(), request.items().size(),
                fullySuccess, partialFail);

        return new AdminBatchUpdateSkuVO(
                request.items().size(), fullySuccess, partialFail, results);
    }

    private FieldResult buildPriceResult(
            AdminSkuUpdateItem item,
            Map<Long, BatchUpdatePriceResponse.ItemResult> priceResults) {
        if (item.price() == null && item.marketPrice() == null) {
            return FieldResult.notModified();
        }
        BatchUpdatePriceResponse.ItemResult result =
                priceResults.get(item.skuId());
        if (result == null) {
            return FieldResult.notModified();
        }
        return result.success()
                ? FieldResult.updated()
                : FieldResult.fail(result.errorCode(), result.message());
    }

    private FieldResult buildInventoryResult(
            AdminSkuUpdateItem item,
            Map<Long, BatchUpdateInventoryResponse.ItemResult> invResults,
            boolean isStock) {
        Integer fieldValue = isStock ? item.stock() : item.lowStockThreshold();
        if (fieldValue == null) {
            return FieldResult.notModified();
        }
        BatchUpdateInventoryResponse.ItemResult result =
                invResults.get(item.skuId());
        if (result == null) {
            return FieldResult.notModified();
        }
        return result.success()
                ? FieldResult.updated()
                : FieldResult.fail(result.errorCode(), result.message());
    }
}