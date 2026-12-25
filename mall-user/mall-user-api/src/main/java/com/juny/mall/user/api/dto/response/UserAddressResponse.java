package com.juny.mall.user.api.dto.response;


import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/25
 */
public record UserAddressResponse(
        Long addressId,
        String receiverName,
        String receiverPhone,
        String province,
        String city,
        String district,
        String detail
) implements Serializable {}
