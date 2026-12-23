package com.juny.mall.bff.admin.dto.request;


import jakarta.validation.constraints.*;

/**
 *
 * Created by jun.Y on 2026/12/12
 */
public record AdminListProductRequest(
        @Positive(message = "类目必须为正数")
        Long categoryId,

        @Pattern(regexp = "DRAFT|ON_SHELF|OFF_SHELF|DELETED",
                message = "状态值必须是 DRAFT/ON_SHELF/OFF_SHELF/DELETED")
        String status,

        @Size(max = 64, message = "关键词不能超过64字符")
        String keyword,

        @Min(value = 1, message = "页码最小为1")
        Integer pageNum,
        @Min(value = 1, message = "每页最少1条")
        @Max(value = 100, message = "每页最多100条")
        Integer pageSize
) {
    public AdminListProductRequest {
        if (pageNum == null) pageNum = 1;
        if (pageSize == null) pageSize = 20;
    }
}
