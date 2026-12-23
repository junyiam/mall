package com.juny.mall.product.application.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.product.api.dto.request.BatchUpdatePriceRequest;
import com.juny.mall.product.api.dto.request.ListAdminSkusRequest;
import com.juny.mall.product.api.dto.response.BatchUpdatePriceResponse;
import com.juny.mall.product.api.dto.response.BatchUpdatePriceResponse.ItemResult;
import com.juny.mall.product.api.dto.response.ListAdminSkusResponse;
import com.juny.mall.product.api.dto.response.ListAdminSkusResponse.AdminSkuItem;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.infrastructure.persistence.converter.ProductPoConverter;
import com.juny.mall.product.infrastructure.persistence.mapper.ProductMapper;
import com.juny.mall.product.infrastructure.persistence.mapper.SkuMapper;
import com.juny.mall.product.infrastructure.persistence.po.ProductPO;
import com.juny.mall.product.infrastructure.persistence.po.SkuPO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.juny.mall.product.api.dto.request.BatchUpdatePriceRequest.*;

/**
 * 后台 SKU 管理用例。
 * <p></p>
 * <b>指改价格</b>：
 * <ul>
 *     <li>直接更新 {@code t_sku.price}/{@code market_price}，不走聚合根全量更新</li>
 *     <li>SQL 加 {@code product_id} 条件防止跨商品修改，加 {@code deleted = 0} 防止修改已删除 SKU</li>
 *     <li>在售商品允许改价格——改价格不改变 SKU 的身份，与"全量替换 SKU"的规则不同</li>
 *     <li>每个 SKU 独立处理，部分失败不中断其他 SKU</li>
 * </ul>
 * Created by jun.Y on 2026/12/21
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductAdminSkuAppService {

    private final ProductMapper productMapper;
    private final SkuMapper skuMapper;
    private final ProductPoConverter converter;

    public ListAdminSkusResponse listAdminSKus(ListAdminSkusRequest request) {
        ProductPO product = productMapper.selectById(request.productId());
        if (product == null) {
            throw new BizException(ProductErrorCode.PRODUCT_NOT_FOUND);
        }

        List<SkuPO> skuPOs = skuMapper.selectAdminSkusByProductId(request.productId());

        List<AdminSkuItem> items = skuPOs.stream()
                .map(this::toAdminSkuItem)
                .toList();

        return new ListAdminSkusResponse(product.getId(), product.getProductName(),
                product.getStatus(), items);

    }

    @Transactional(rollbackFor = Exception.class)
    public BatchUpdatePriceResponse batchUpdatePrice(BatchUpdatePriceRequest request) {

        // 校验商品是否存在
        ProductPO product = productMapper.selectById(request.productId());
        if (product == null) {
            throw new BizException(ProductErrorCode.PRODUCT_NOT_FOUND);
        }

        List<ItemResult> results = new ArrayList<>();
        int successCount = 0;

        for (PriceUpdateItem item : request.items()) {
            if (item.price() == null && item.marketPrice() == null) {
                results.add(new ItemResult(item.skuId(), false,
                        ProductErrorCode.PRODUCT_PARAM_INVALID.getCode(),
                        "price 和 marketPrice 至少填写一个"));
                continue;
            }
            try {
                int affected = skuMapper.updatePriceByProductAndSku(
                        request.productId(), item.skuId(),
                        item.price(), item.marketPrice());
                if (affected == 0) {
                    // SKU 不存在、不属于该商品、或已逻辑删除
                    results.add(new ItemResult(item.skuId(), false,
                            ProductErrorCode.SKU_NOT_FOUND.getCode(),
                            ProductErrorCode.SKU_NOT_FOUND.getMessage()));
                } else {
                    results.add(new ItemResult(item.skuId(), true, null, null));
                    successCount++;
                }
            } catch (Exception e) {
                log.error("batch update price failed, skuId={}", item.skuId(), e);
                results.add(new ItemResult(item.skuId(), false,
                        ProductErrorCode.PRODUCT_DB_ERROR.getCode(),
                        ProductErrorCode.PRODUCT_DB_ERROR.getMessage()));
            }
        }

        log.info("batch price update completed, productId={}, total={}, success={}, fail={}",
                request.productId(), request.items().size(), successCount,
                request.items().size() - successCount);

        return new BatchUpdatePriceResponse(
                request.items().size(), successCount,
                request.items().size() - successCount, results);
    }

    private AdminSkuItem toAdminSkuItem(SkuPO po) {
        Map<String, String> attrs = converter.parseAttributes(po.getAttributes());
        return new AdminSkuItem(
                po.getId(), po.getSkuCode(), po.getSkuName(),
                attrs, po.getPrice(), po.getMarketPrice(), po.getStatus());
    }
}
