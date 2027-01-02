package com.juny.mall.bff.admin.dto.response;


import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record AdminProductDetailVO(
        // 雪花 ID 超过 JS Number.MAX_SAFE_INTEGER，序列化为字符串避免前端精度丢失
        @JsonSerialize(using = ToStringSerializer.class)
        Long productId,
        String productName,
        Long categoryId,
        String categoryPath,
        String brandName,
        String status,
        List<AdminSkuVO> skus,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        String mainImage
) implements Serializable {}
