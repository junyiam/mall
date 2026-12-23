package com.juny.mall.order.api.dto.response;


import java.math.BigDecimal;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/22
 */
public record OrderDetailResponse(
        Long orderId,
        String orderNo,
        Long userId,
        String status,
        BigDecimal totalAmount,
        BigDecimal discountAmount,
        BigDecimal freightAmount,
        BigDecimal payAmount,
        String receiverName,
        String receiverPhone,
        String receiverProvince,
        String receiverCity,
        String receiverDistrict,
        String receiverDetail,
        String remark,
        String payDeadline,
        String paidAt,
        List<OrderLineResponse> lines
) {}