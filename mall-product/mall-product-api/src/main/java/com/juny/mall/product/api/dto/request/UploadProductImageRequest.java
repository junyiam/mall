package com.juny.mall.product.api.dto.request;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * 上传商品图片请求。
 * 图片字节通过 Dubbo 传输——适用于后台低频上传。
 * 高并发/大图场景建议用预签名直传接口。
 * Created by jun.Y on 2026/12/26
 */
public record UploadProductImageRequest(
        /** 商品ID, null 或 0 表示商品尚未创建（上传先行）*/
        Long productId,

        /** SKU ID，null 表示商品主图 */
        Long skuId,

        @NotBlank @Size(max = 64) String contentType,
        @NotBlank @Size(max = 8) String extension,
        @NotNull byte[] bytes
) implements Serializable {}
