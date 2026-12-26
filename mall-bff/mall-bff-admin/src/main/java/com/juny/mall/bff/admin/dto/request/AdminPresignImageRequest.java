package com.juny.mall.bff.admin.dto.request;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * 预签名上传请求（前端直传）。
 * 后台前端先调此接口拿预签名 URL，再 PUT 上传到 RustFS。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
public record AdminPresignImageRequest(
        Long productId,
        Long skuId,
        @NotBlank @Size(max = 64) String contentType,
        @NotBlank @Size(max = 8) String extension
) implements Serializable {}
