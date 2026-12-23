package com.juny.mall.inventory.api.dto.response;


import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/17
 */
public record StockOperationResponse(
        Long skuId,
        int availableStock,
        int lockedStock,
        int soldStock,
        boolean idempotentHit
) implements Serializable {}
