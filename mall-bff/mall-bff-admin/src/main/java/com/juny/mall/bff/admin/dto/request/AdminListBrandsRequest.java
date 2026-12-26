package com.juny.mall.bff.admin.dto.request;


import java.io.Serializable;

/**
 * 后台品牌列表查询请求（不分页）。
 * <p>
 * {@code includeDisabled} 缺省为 {@code true}——后台品牌选择器/管理列表
 * 默认展示全部品牌（含禁用）；只看可用品牌时显式传 {@code false}。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
public record AdminListBrandsRequest(
        Boolean includeDisabled
) implements Serializable {

    public AdminListBrandsRequest {
        if (includeDisabled == null) {
            includeDisabled = true;
        }
    }
}
