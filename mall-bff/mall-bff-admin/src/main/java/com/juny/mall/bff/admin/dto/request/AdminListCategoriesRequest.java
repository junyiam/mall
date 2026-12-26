package com.juny.mall.bff.admin.dto.request;


import jakarta.validation.constraints.Min;

import java.io.Serializable;

/**
 * 后台类目查询请求。
 * <p>
 * {@code parentId} 默认0——查询一级类目。
 * {@code includeDisabled} 默认 true——后台管理员年全部 类目（含禁用）。
 * Created by jun.Y on 2026/12/26
 */
public record AdminListCategoriesRequest(
        @Min(value = 0, message = "父类目ID必须为非负数")
        Long parentId,

        Boolean includeDisabled
) implements Serializable {
    public AdminListCategoriesRequest {
        if (parentId == null) {
            parentId = 0L;
        }
        if (includeDisabled == null) {
            includeDisabled = true;
        }
    }
}
