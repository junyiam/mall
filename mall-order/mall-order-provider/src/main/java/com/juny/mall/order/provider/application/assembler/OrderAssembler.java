package com.juny.mall.order.provider.application.assembler;


import com.juny.mall.order.api.dto.response.OrderDetailResponse;
import com.juny.mall.order.api.dto.response.OrderLineResponse;
import com.juny.mall.order.provider.domain.model.aggregate.Order;
import com.juny.mall.order.provider.domain.model.aggregate.OrderItem;
import com.juny.mall.order.provider.domain.model.valueobject.Money;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/24
 */
@Mapper
public interface OrderAssembler {

    OrderAssembler INSTANCE = Mappers.getMapper(OrderAssembler.class);

    @Mapping(target = "orderId", source = "id")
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
    @Mapping(target = "payDeadline", expression = "java(order.getPayDeadline() == null ? null : order.getPayDeadline().toString())")
    @Mapping(target = "paidAt", expression = "java(order.getPaidAt() == null ? null : order.getPaidAt().toString())")
    @Mapping(target = "lines", source = "items")
    OrderDetailResponse toDetailResponse(Order order);

    List<OrderLineResponse> toLineResponses(List<OrderItem> items);

    @Mapping(target = "itemId", source = "id")
    OrderLineResponse toLineResponse(OrderItem item);

    /**
     * Money 值对象 → BigDecimal 金额，供明细的 unitPrice/subtotal 映射复用。
     */
    default BigDecimal map(Money money) {
        return money == null ? null : money.amount();
    }
}
