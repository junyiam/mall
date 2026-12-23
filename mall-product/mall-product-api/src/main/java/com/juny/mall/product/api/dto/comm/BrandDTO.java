package com.juny.mall.product.api.dto.comm;


import java.io.Serializable;

/**
 * 品牌，响应侧对象，零校验
 * Created by jun.Y on 2026/12/11
 */
public record BrandDTO(
        Long brandId,
        String brandName,
        String logo
) implements Serializable {}
