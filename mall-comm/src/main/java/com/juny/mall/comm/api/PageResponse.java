package com.juny.mall.comm.api;


import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PageResponse<T>(
        List<T> records,
        long total,
        int pageNum,
        int pageSize
) {
    public static <T> PageResponse<T> of(List<T> records, long total,
                                         int pageNum, int pageSize) {
        return new PageResponse<>(records == null ? List.of() : records, total, pageNum, pageSize);
    }

    public static <T> PageResponse<T> empty(int pageNum, int pageSize) {
        return new PageResponse<>(List.of(), 0L, pageNum, pageSize);
    }
}
