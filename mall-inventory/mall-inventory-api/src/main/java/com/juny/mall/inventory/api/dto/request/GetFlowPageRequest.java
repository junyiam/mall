package com.juny.mall.inventory.api.dto.request;


import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/17
 */
public record GetFlowPageRequest(
        @NotNull Long skuId,
        @Min(1) Integer pageNum,
        @Min(1) @Max(100) Integer pageSize
) implements Serializable {
    public GetFlowPageRequest {
        if (pageNum == null) pageNum = 1;
        if (pageSize == null) pageSize = 20;
    }
}
