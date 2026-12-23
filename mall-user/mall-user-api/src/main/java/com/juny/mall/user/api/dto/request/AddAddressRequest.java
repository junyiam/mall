package com.juny.mall.user.api.dto.request;

import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
public record AddAddressRequest(
        @NotNull Long customerId,
        @NotBlank @Size(max = 64) String receiverName,
        @NotBlank @Size(max = 20) String receiverPhone,
        @NotBlank @Size(max = 32) String province,
        @NotBlank @Size(max = 32) String city,
        @NotBlank @Size(max = 32) String district,
        @NotBlank @Size(max = 256) String detail,
        @Size(max = 16) String tag,
        Boolean isDefault
) implements Serializable {
}
