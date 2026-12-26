package com.juny.mall.product.api.dto.response;


import java.io.Serializable;

/**
 * 品牌节点响应（后台品牌列表，不分页）。
 * <p>
 * 字段与 {@code t_brand} 显式列对应；该表无 sort/level/path 列，
 * 不照搬类目 {@code CategoryNodeResponse} 的层级字段。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
public record BrandNodeResponse(
        Long brandId,
        String brandName,
        String logo,
        Integer status
) implements Serializable {}
