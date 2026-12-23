package com.juny.mall.product.api.dto.comm;


import java.io.Serializable;

/**
 * 类目，响应侧对象，零校验
 * Created by jun.Y on 2026/12/11
 */
public record CategoryDTO(
        Long categoryId,
        String categoryPath,
        String categoryName
) implements Serializable {}

