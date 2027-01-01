package com.juny.mall.order.provider.application.port;


import com.juny.mall.product.api.dto.request.ListProductRequest;
import com.juny.mall.product.api.dto.response.ProductDetailResponse;
import com.juny.mall.product.api.dto.response.ProductPageResponse;
import com.juny.mall.product.api.dto.response.SkuDetailResponse;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 商品读模型查询端口（CQRS 读侧）。
 * <p><b>契约约束</b>（CLAUDE.md §4）：
 * <ul>
 *   <li>只返回 DTO——<b>不加载聚合根</b>（ArchUnit `query_port_returns_dto_not_aggregate` 强制）</li>
 *   <li>实现直接查 Mapper 转 DTO，不经过 Repository</li>
 *   <li>只读——不放写操作（缓存失效走独立的 `ProductDetailCachePort`，不在此）</li>
 * </ul>
 * <p>
 * <b>返回 null</b>：记录不存在返回 null——由应用服务决定是否抛 {@code BizException}。
 * <p>
 * Created by jun.Y on 2026/12/24
 */
public interface ProductQueryPort {

    /**
     * 查商品详情（读模型，含 Redis 缓存——QueryPortImpl 内部组合 `ProductDetailCachePort`）
     * 不存在返回 {@code null}
     */
    ProductDetailResponse getProductDetail(Long productId);

    /**
     * 查 SKU 快照（读模型，不查缓存）。不存在返回 {@code null}。
     */
    SkuDetailResponse getSkuDetail(Long skuId);

    /**
     * 分页查询商品列表（读模型，不查缓存）。返回空页（非 null）当无数据。
     */
    ProductPageResponse listProducts(ListProductRequest request);

//    /**
//     * 查询 SKU 快照。SKU 不存在或下架返回 null。
//     */
//    ProductSkuSnapshot getSku(Long skuId);
//
//    /**
//     * SKU 快照——订单域自己的视图，不依赖 mall-product-api 的 DTO。
//     */
//    record ProductSkuSnapshot(
//            Long skuId,
//            String skuName,
//            String skuImage,
//            Map<String, String> attributes,
//            BigDecimal price
//    ) {}
}
