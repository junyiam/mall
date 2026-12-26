package com.juny.mall.product.api.dto.response;


import java.io.Serializable;

/**
 * 类目节点响应。
 * <p>
 * 饮食类目的完整性——id、parentId、名称、层级、路径、图标、排序、状态。
 * 后台类目树展示和 C 端类目导航共用此响应——字段完整度足够两种场景。
 * Created by jun.Y on 2026/12/26
 */
public record CategoryNodeResponse(
        Long categoryId,
        Long parentId,
        String categoryName,
        Integer level,
        String path,
        String icon,
        Integer sort,
        Integer status
) implements Serializable {}
