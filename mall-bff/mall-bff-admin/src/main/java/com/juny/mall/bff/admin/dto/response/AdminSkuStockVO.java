package com.juny.mall.bff.admin.dto.response;


import java.math.BigDecimal;
import java.util.Map;

/**
 * 后台 SKU 库存列表项。
 * 字段对应前端弹窗展示的 6 列：SKU编号、SKU名称、属性、销售价格、商品库存、库存预警值。
 * Created by jun.Y on 2026/12/21
 */
public record AdminSkuStockVO(
        Long skuId,
        String skuCode,
        String skuName,
        Map<String, String> attributes,
        BigDecimal price,
        int stock,
        Integer lowStockThreshold
) {}