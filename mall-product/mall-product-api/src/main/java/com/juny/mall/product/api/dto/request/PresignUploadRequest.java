package com.juny.mall.product.api.dto.request;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/26
 */
public record PresignUploadRequest(
        Long productId,
        Long skuId,
        @NotBlank @Size(max = 64) String contentType,
        @NotBlank @Size(max = 8) String extension
) implements Serializable {}
