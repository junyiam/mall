package com.juny.mall.order.provider.application.port;


import java.math.BigDecimal;
import java.util.Map;

/**
 * 商品查询端口（防腐层）。
 * 下单时读取 SKU 的价格、名称、图片、规格快照——快照固化到订单明细，
 * 后继商品变更不影响历史订单。
 * <p>
 * Created by jun.Y on 2026/12/24
 */
public interface ProductQueryPort {

    /**
     * 查询 SKU 快照。SKU 不存在或下架返回 null。
     */
    ProductSkuSnapshot getSku(Long skuId);

    /**
     * SKU 快照——订单域自己的视图，不依赖 mall-product-api 的 DTO。
     */
    record ProductSkuSnapshot(
            Long skuId,
            String skuName,
            String skuImage,
            Map<String, String> attributes,
            BigDecimal price
    ) {}
}
