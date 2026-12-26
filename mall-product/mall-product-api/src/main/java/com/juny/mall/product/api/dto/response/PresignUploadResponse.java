package com.juny.mall.product.api.dto.response;


import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/26
 */
public record PresignUploadResponse(
        String uploadUrl,
        String imageUrl,
        String objectKey
) implements Serializable {}
