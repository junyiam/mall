package com.juny.mall.bff.admin.dto.response;


import java.io.Serializable;

/**
 * 后台品牌节点 VO（不分页列表项）。
 * <p>
 * 字段与 {@code mall-product-api} 的 {@code BrandNodeResponse} 一一对应，
 * BFF 防腐层只做透传式翻译，不暴露 Dubbo 契约类型给前端。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
public record AdminBrandNodeVO(
        Long brandId,
        String brandName,
        String logo,
        Integer status
) implements Serializable {
}
