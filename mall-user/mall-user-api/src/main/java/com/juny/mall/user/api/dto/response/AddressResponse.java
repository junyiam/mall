package com.juny.mall.user.api.dto.response;

import java.io.Serializable;

import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
public record AddressResponse(
        Long addressId,
        String receiverName,
        String receiverPhone,
        String province,
        String city,
        String district,
        String detail,
        String tag,
        Boolean isDefault,
        LocalDateTime createdAt
) implements Serializable {}