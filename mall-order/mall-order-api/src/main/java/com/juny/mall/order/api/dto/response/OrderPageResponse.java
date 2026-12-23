package com.juny.mall.order.api.dto.response;


import java.io.Serializable;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/22
 */
public record OrderPageResponse(
        List<OrderDetailResponse> records,
        long total,
        int pageNum,
        int pageSize
) implements Serializable {
    public OrderPageResponse {
        if (records == null) records = List.of();
    }
}