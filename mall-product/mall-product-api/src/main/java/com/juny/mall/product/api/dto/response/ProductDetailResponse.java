package com.juny.mall.product.api.dto.response;


import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record ProductDetailResponse(
        Long productId,
        String productName,
        Long categoryId,
        String categoryPath,
        String brandName,
        String status,
        List<SkuDetailResponse> skus,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        String mainImage
) implements Serializable {
}