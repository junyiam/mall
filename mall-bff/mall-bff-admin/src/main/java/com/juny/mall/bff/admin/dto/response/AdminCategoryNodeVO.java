package com.juny.mall.bff.admin.dto.response;


import java.io.Serializable;

/**
 * 后台类目节点 VO。
 * <p>
 * 字段 与 {@code CategoryNodeResponse} 一致——后台需要看到完整类目属性
 * （含 status 用于展示启用/禁用状态、sort 用于排序展示）。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
public record AdminCategoryNodeVO(
        Long categoryId,
        Long parentId,
        String categoryName,
        Integer level,
        String path,
        String icon,
        Integer sort,
        Integer status
) implements Serializable {
}
