package com.juny.mall.product.api.dto.request;


import java.io.Serializable;

/**
 * 查询品牌列表请求（不分页）。
 * <p>
 * {@code includeDisabled}：后台管理员传 {@code true} 看全部（含禁用）；
 * C 端或只展示可用品牌时传 {@code false}/{@code null}。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
public record ListBrandsRequest(
        Boolean includeDisabled
) implements Serializable {

    public ListBrandsRequest {
        if (includeDisabled == null) {
            includeDisabled = false;
        }
    }
}
