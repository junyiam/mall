package com.juny.mall.product.api.dto.request;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.io.Serializable;

/**
 * 查询类目列表请求。
 * <p>
 * {@code parentId=0} 查询一级类目; {@code parentId=一级ID} 查询二级; 以些类推。
 * {@code includeDisabled}：后台管理员传 {@code true} 看全部 （含禁用），
 * C 端传 {@code false} 或 {@code null} 只看启用的。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
public record ListCategoriesRequest(
        @NotNull(message = "父类目ID不能为空")
        @Min(value = 0, message = "父类目ID必须为非负数")
        Long parentId,

        Boolean includeDisabled
) implements Serializable {
    public ListCategoriesRequest {
        if (includeDisabled == null) {
            includeDisabled = false;
        }
    }
}
