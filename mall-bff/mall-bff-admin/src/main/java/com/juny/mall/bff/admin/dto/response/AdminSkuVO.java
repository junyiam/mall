package com.juny.mall.bff.admin.dto.response;


import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Map;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public record AdminSkuVO(
        @JsonSerialize(using = ToStringSerializer.class)
        Long skuId,
        String skuName,
        BigDecimal price,
        BigDecimal marketPrice,
        String skuImage,
        Map<String, String> attributes,
        String status
) implements Serializable {}
