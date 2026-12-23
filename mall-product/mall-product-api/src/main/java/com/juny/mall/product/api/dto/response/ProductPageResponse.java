package com.juny.mall.product.api.dto.response;


import java.io.Serializable;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record ProductPageResponse(
        List<ProductDetailResponse> records,
        long total,
        int pageNum,
        int pageSize
) implements Serializable {
    public ProductPageResponse {
        if (records == null) records = List.of();
    }
}