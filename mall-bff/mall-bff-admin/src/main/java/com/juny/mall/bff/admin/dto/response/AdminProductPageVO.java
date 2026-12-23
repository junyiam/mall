package com.juny.mall.bff.admin.dto.response;


import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record AdminProductPageVO(
        List<AdminProductDetailVO> records,
        long total,
        int pageNum,
        int pageSize
) {
    public AdminProductPageVO {
        if (records == null) {
            records = List.of();
        }
    }
}