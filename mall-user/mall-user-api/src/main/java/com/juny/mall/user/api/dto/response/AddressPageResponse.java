package com.juny.mall.user.api.dto.response;

import java.io.Serializable;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
public record AddressPageResponse(
        List<AddressResponse> addresses
) implements Serializable {}