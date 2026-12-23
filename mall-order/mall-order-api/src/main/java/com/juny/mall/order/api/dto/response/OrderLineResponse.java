package com.juny.mall.order.api.dto.response;


import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Map;

/**
 *
 * Created by jun.Y on 2026/12/22
 */
public record OrderLineResponse(
        Long itemId,
        Long skuId,
        String skuName,
        String skuImage,
        Map<String, String> skuAttributes,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal subtotal
) implements Serializable {}