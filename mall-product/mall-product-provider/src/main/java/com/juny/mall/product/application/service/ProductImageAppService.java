package com.juny.mall.product.application.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.product.api.dto.request.PresignUploadRequest;
import com.juny.mall.product.api.dto.request.UploadProductImageRequest;
import com.juny.mall.product.api.dto.response.PresignUploadResponse;
import com.juny.mall.product.api.dto.response.UploadProductImageResponse;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.infrastructure.storage.ProductImageStorage;
import com.juny.mall.product.infrastructure.storage.RustFSProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 商品图片上传用例。
 * <p>
 * <b>上传与商品的解耦</b>：上传接口独立于商品 CRUD——
 * 管理员先上传图片拿到 URL，再在创建/修改商品时填入 {@code mainImage}
 * 或 {@code skuImage}。上传时 {@code productId} 可传 0（商品尚未创建），
 * 对象键落到 {@code product/temp/...}。
 * <b>上传前校验</b>:扩展名、Content-Type、文件魔数、大小上限。
 * <b>上传后返回 URL</b>：商品 CRUD 只保存 URL，不感知 RustFS。
 * <b>预签名直传</b>：高并发/大图场景用 {@link #presign}——
 * 后端只签发 URL，图片流量不经过应用服务器。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductImageAppService {

    private final ProductImageStorage imageStorage;
    private final RustFSProperties rustFSProperties;

    /**
     * 后端中转上传。
     * 校验格式/魔数/大小后存入 RustFS， 返回公开 URL。
     */
    public UploadProductImageResponse upload(UploadProductImageRequest request) {
        // 1. 大小校验
        long maxBytes = rustFSProperties.getMaxImageBytes();
        if (request.bytes().length > maxBytes) {
            log.warn("product image too large, size={}, max={}",
                    request.bytes().length, maxBytes);
            throw new BizException(ProductErrorCode.PRODUCT_IMAGE_INVALID);
        }

        // 2. 格式校验：扩展名 + Content-Type + 魔数
        ProductImageValidator.validate(
                request.bytes(), request.contentType(), request.extension());

        // 3. 存入 RustFS
        String url = imageStorage.upload(
                request.productId(), request.skuId(),
                request.bytes(), request.contentType(), request.extension());

        String objectKey = extractObjectKey(url);
        log.info("product image uploaded via provider, productId={}, skuId={},objectKey={}",
                request.productId(), request.skuId(), objectKey);

        return new UploadProductImageResponse(url, objectKey);
    }

    /**
     * 生成预签名上传 URL（前端直传）。
     * 后端只签发 URL，不传输图片字节。
     */
    public PresignUploadResponse presign(PresignUploadRequest request) {
        // 校验扩展名 与 Content-Type（不检验魔数——前端直传，服务端看不到字节）
        if (!isAllowedExtension(request.extension())) {
            throw new BizException(ProductErrorCode.PRODUCT_IMAGE_INVALID);
        }
        if (!isAllowedContentType(request.contentType())) {
            throw new BizException(ProductErrorCode.PRODUCT_IMAGE_INVALID);
        }

        ProductImageStorage.PresignedImage presigned = imageStorage.presignUpload(
                request.productId(), request.skuId(),
                request.contentType(), request.extension());

        log.info("presign upload url generated, productId={}, skuId={}, objectKey={}",
                request.productId(), request.skuId(), presigned.objectKey());

        // objectKey/publicUrl 由存储层在构建时直接给出，不能从预签名 URL 反解
        // （其 host 是 S3 endpoint 且带 X-Amz 签名查询串）
        return new PresignUploadResponse(
                presigned.uploadUrl(),
                presigned.publicUrl(),
                presigned.objectKey()
        );
    }

    private boolean isAllowedExtension(String ext) {
        if (ext == null) return false;
        String lower = ext.toLowerCase();
        return "jpg".equals(lower) || "jpeg".equals(lower)
                || "png".equals(lower) || "webp".equals(lower);
    }

    private boolean isAllowedContentType(String contentType) {
        return "image/jpeg".equals(contentType)
                || "image/png".equals(contentType)
                || "image/webp".equals(contentType);
    }

    /**
     * 从 URL 提取对象键。
     * 预签名 URL 的 query 参数去掉后，路径部分去掉 publicDomain 前缀即对象键。
     *
     * @param url
     * @return
     */
    private String extractObjectKey(String url) {
        String domain = rustFSProperties.getPublicDomain();
        if (domain.endsWith("/")) {
            domain = domain.substring(0, domain.length() - 1);
        }
        if (url.startsWith(domain + "/")) {
            return url.substring(domain.length() + 1);
        }
        return url;
    }
}
