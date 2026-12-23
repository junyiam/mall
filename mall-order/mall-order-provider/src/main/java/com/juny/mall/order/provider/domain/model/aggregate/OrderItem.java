package com.juny.mall.order.provider.domain.model.aggregate;


import com.juny.mall.order.provider.domain.model.valueobject.Money;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 订单明细实体，持有下单时刻的商品快照。
 * skuName/skuImage/skuAttributes/unitPrice 在创建时固化，后续商品变化不影响历史订单。
 * Created by jun.Y on 2026/12/23
 */
public class OrderItem {

    private Long id;
    private Long skuId;
    private String skuName;
    private String skuImage;
    private Map<String, String> skuAttributes;
    private Money unitPrice;
    private int quantity;

    private OrderItem() {}

    public static OrderItem create(Long id, Long skuId, String skuName,
                                   String skuImage, Map<String, String> attributes,
                                   Money unitPrice, int quantity) {
        if (skuId == null || skuId <= 0) throw new IllegalArgumentException("skuId must be positive");
        if (unitPrice == null) throw new IllegalArgumentException("unitPrice required");
        if (quantity <= 0) throw new IllegalArgumentException("quantity must be positive");
        OrderItem item = new OrderItem();
        item.id = id;
        item.skuId = skuId;
        item.skuName = skuName;
        item.skuImage = skuImage;
        item.skuAttributes = attributes == null ? Map.of() : Map.copyOf(attributes);
        item.unitPrice = unitPrice;
        item.quantity = quantity;
        return item;
    }

    public Money subtotal() {
        return new Money(unitPrice.amount().multiply(BigDecimal.valueOf(quantity)));
    }

    public Long getId() {
        return id;
    }

    public Long getSkuId() {
        return skuId;
    }

    public String getSkuName() {
        return skuName;
    }

    public String getSkuImage() {
        return skuImage;
    }

    public Map<String, String> getSkuAttributes() {
        return skuAttributes;
    }

    public Money getUnitPrice() {
        return unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }
}
