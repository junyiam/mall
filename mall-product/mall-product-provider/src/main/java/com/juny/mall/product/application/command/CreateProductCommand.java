package com.juny.mall.product.application.command;


import com.juny.mall.product.api.dto.comm.SkuDTO;

import java.util.List;
import java.util.Map;

/**
 * 创建商品用例的入参 Command（应用层内部数据载体，record 不可变）。
 * <p>
 * Created by jun.Y on 2026/12/11
 */
public record CreateProductCommand(
        String productName,
        Long categoryId,
        Long brandId,
        List<SkuDTO> skus,
        String mainImage,
        Map<Long, String> attrs
) {
    public CreateProductCommand {
        if (skus == null) {
            skus = List.of();
        }
        if (attrs == null) {
            attrs = Map.of();
        }
    }
}
