package com.juny.mall.order.api.dto.request;


import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/22
 */
public record ListOrderRequest(
        @NotNull @Positive Long userId,
        @Size(max = 16) String status,
        @Min(1) Integer pageNum,
        @Min(1) @Max(100) Integer pageSize
) implements Serializable {
    public ListOrderRequest {
        if (pageNum == null) pageNum = 1;
        if (pageSize == null) pageSize = 20;
    }
}