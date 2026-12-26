package com.juny.mall.bff.admin.dto.response;


/**
 *
 * Created by jun.Y on 2026/12/26
 */
public record AdminImageUploadVO(
        String imageUrl,
        String objectKey,
        String uploadUrl    // 仅预签名直传返回
) {}
