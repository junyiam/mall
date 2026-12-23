package com.juny.mall.order.provider.infrastructure.persistence.converter;


import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.juny.mall.order.provider.domain.model.aggregate.Order;
import com.juny.mall.order.provider.domain.model.aggregate.OrderItem;
import com.juny.mall.order.provider.domain.model.enums.OrderStatus;
import com.juny.mall.order.provider.domain.model.valueobject.Money;
import com.juny.mall.order.provider.domain.model.valueobject.OrderNo;
import com.juny.mall.order.provider.domain.model.valueobject.ReceiverInfo;
import com.juny.mall.order.provider.infrastructure.persistence.po.OrderItemPO;
import com.juny.mall.order.provider.infrastructure.persistence.po.OrderPO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.util.Map;

/**
 *
 * Created by jun.Y on 2026/12/23
 */
@Mapper(componentModel = "spring")
public interface OrderPOConverter {

    ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    TypeReference<Map<String, String>> ATTRIBUTES_TYPE = new TypeReference<>() {};

    @Mapping(target = "id", source = "id")
    @Mapping(target = "orderNo", source = "orderNo.value")
    @Mapping(target = "status", expression = "java(order.getStatus().name())")
    @Mapping(target = "totalAmount", source = "totalAmount.amount")
    @Mapping(target = "discountAmount", source = "discountAmount.amount")
    @Mapping(target = "freightAmount", source = "freightAmount.amount")
    @Mapping(target = "payAmount", source = "payAmount.amount")
    @Mapping(target = "receiverName", source = "receiverInfo.name")
    @Mapping(target = "receiverPhone", source = "receiverInfo.phone")
    @Mapping(target = "receiverProvince", source = "receiverInfo.province")
    @Mapping(target = "receiverCity", source = "receiverInfo.city")
    @Mapping(target = "receiverDistrict", source = "receiverInfo.district")
    @Mapping(target = "receiverDetail", source = "receiverInfo.detail")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "version", source = "version")
    OrderPO toPO(Order order);

    default OrderItemPO toItemPO(OrderItem item, Long orderId, String orderNo, Long userId) {
        OrderItemPO po = new OrderItemPO();
        po.setId(item.getId());
        po.setOrderId(orderId);
        po.setOrderNo(orderNo);
        po.setUserId(userId);
        po.setSkuId(item.getSkuId());
        po.setSkuName(item.getSkuName());
        po.setSkuImage(item.getSkuImage());
        po.setSkuAttributes(serializeAttributes(item.getSkuAttributes()));
        po.setUnitPrice(item.getUnitPrice().amount());
        po.setQuantity(item.getQuantity());
        po.setSubtotal(item.subtotal().amount());
        return po;
    }

    default Order toDomain(OrderPO po, List<OrderItemPO> itemPOs) {
        ReceiverInfo receiver = new ReceiverInfo(
                po.getReceiverName(), po.getReceiverPhone(),
                po.getReceiverProvince(), po.getReceiverCity(),
                po.getReceiverDistrict(), po.getReceiverDetail());
        List<OrderItem> items = itemPOs.stream().map(this::toItemDomain).toList();
        return Order.reconstitute(
                po.getId(), new OrderNo(po.getOrderNo()), po.getUserId(),
                po.getIdempotencyKey(), OrderStatus.valueOf(po.getStatus()),
                items, Money.of(po.getTotalAmount()),
                Money.of(po.getDiscountAmount()), Money.of(po.getFreightAmount()),
                Money.of(po.getPayAmount()), receiver, po.getRemark(),
                po.getPayDeadline(), po.getPaidAt(), po.getCancelledAt(),
                po.getCancelReason(), po.getFinishedAt(), po.getVersion(),
                po.getCreatedAt(), po.getUpdatedAt());
    }

    default OrderItem toItemDomain(OrderItemPO po) {
        return OrderItem.create(
                po.getId(), po.getSkuId(), po.getSkuName(), po.getSkuImage(),
                parseAttributes(po.getSkuAttributes()),
                Money.of(po.getUnitPrice()), po.getQuantity());
    }

    default String serializeAttributes(Map<String, String> attributes) {
        if (attributes == null || attributes.isEmpty()) return null;
        try {
            return OBJECT_MAPPER.writeValueAsString(attributes);
        } catch (Exception e) {
            throw new IllegalStateException("serialize failed", e);
        }
    }

    default Map<String, String> parseAttributes(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return OBJECT_MAPPER.readValue(json, ATTRIBUTES_TYPE);
        } catch (Exception e) {
            return Map.of();
        }
    }
}
