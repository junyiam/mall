package com.juny.mall.product.api.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record ListProductRequest(
        @Positive(message = "类目ID必须为正数")
        Long categoryId,

        @Size(max = 16, message = "状态值不能超过16字符")
        String status,

        @Size(max = 64, message = "关键词不能超过64字符")
        String keyword,

        @Min(value = 1, message = "页码最小为1")
        Integer pageNum,

        @Min(value = 1, message = "每页最少1条")
        @Max(value = 100, message = "每页最多100条")
        Integer pageSize
) implements Serializable {
    public ListProductRequest {
        if (pageNum == null) pageNum = 1;
        if (pageSize == null) pageSize = 20;
    }
}