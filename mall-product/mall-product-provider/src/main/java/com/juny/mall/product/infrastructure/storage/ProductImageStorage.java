package com.juny.mall.product.infrastructure.storage;


import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.product.api.enums.ProductErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
import java.util.UUID;

/**
 * 商品图片对象存储服务。
 * <p>
 * <b>对象键规范</b>：{@code products/{productId}/{skuId-or-main}/{uuid}.{ext}}
 * <ul>
 *   <li>按 productId 分目录——删除商品时可按前缀批量清理</li>
 *   <li>UUID 文件名——避免命名冲突，替换图片时 URL 自然变化，CDN 缓存天然失效</li>
 *   <li>productId 为 0 表示商品尚未创建（上传先行模式）</li>
 * </ul>
 * <b>两种上传模式</b>：
 * <ul>
 *   <li>{@link #upload} —— 后端中转，服务端推送字节到 RustFS，适合后台低频上传</li>
 *   <li>{@link #presignUpload} —— 预签名直传，前端拿 URL 后 PUT 上传，
 *       图片流量不经过应用服务器，适合高并发/大图场景</li>
 * </ul>
 *
 * Created by jun.Y on 2026/12/26
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductImageStorage {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final RustFSProperties props;

    /**
     * 后端中转上传：服务端推送图片字节到 RustFS。
     *
     * @param productId   商品ID，0 表示商品尚未创建
     * @param skuId       SKU ID，null 表示商品主图
     * @param bytes       图片字节
     * @param contentType MIME 类型，如 image/jpeg
     * @param extension   文件扩展名，如 jpg
     * @return 公开访问 URL
     */
    public String upload(Long productId, Long skuId, byte[] bytes,
                         String contentType, String extension) {
        String objectKey = buildObjectKey(productId, skuId, extension);
        try {
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(props.getBucket())
                            .key(objectKey)
                            .contentType(contentType)
                            .build(),
                    RequestBody.fromBytes(bytes));
            String url = publicUrl(objectKey);
            log.info("product image uploaded, objectKey={}, size={}, url={}",
                    objectKey, bytes.length, url);
            return url;
        } catch (Exception e) {
            log.error("product image upload failed, objectKey={}, size={}",
                    objectKey, bytes.length, e);
            throw new SystemException(
                    ProductErrorCode.PRODUCT_IMAGE_UPLOAD_FAILED, e);
        }
    }

    /**
     * 预签名上传结果。
     *
     * @param objectKey  对象键，构建时即确定；直接返回，避免从带 {@code ?X-Amz-...}
     *                   查询串且 host 为 S3 endpoint 的预签名 URL 反解（容易把签名参数
     *                   或 endpoint/CDN 域名差异带入 objectKey）
     * @param uploadUrl  预签名 PUT URL，前端直传 RustFS
     * @param publicUrl  上传完成后落库/回显的公开访问 URL
     */
    public record PresignedImage(String objectKey, String uploadUrl, String publicUrl) {
    }

    /**
     * 生成预签名上传 URL：前端拿到后用 PUT 上传。
     * 预签名 URL 的有效期见 {@link RustFSProperties#getPresignMinutes()}。
     * 前端上传时的 Content-Type 必须与预签名时一致，否则 RustFS 拒绝。
     */
    public PresignedImage presignUpload(Long productId, Long skuId,
                                        String contentType, String extension) {
        String objectKey = buildObjectKey(productId, skuId, extension);
        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(props.getPresignMinutes()))
                .putObjectRequest(PutObjectRequest.builder()
                        .bucket(props.getBucket())
                        .key(objectKey)
                        .contentType(contentType)
                        .build())
                .build();
        String uploadUrl = s3Presigner.presignPutObject(presignRequest)
                .url().toString();
        return new PresignedImage(objectKey, uploadUrl, publicUrl(objectKey));
    }

    /**
     * 删除对象。
     * 删除失败只打日志不抛异常——图片是附属资源，残留对象不影响主流程，
     * 由定时巡检兜底清理。
     *
     * @param url 图片的公开 URL 或对象键
     */
    public void delete(String url) {
        if (url == null || url.isBlank()) {
            return;
        }
        String objectKey = extractObjectKey(url);
        if (objectKey == null) {
            log.warn("cannot extract objectKey from url, skip delete, url={}", url);
            return;
        }
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(props.getBucket())
                    .key(objectKey)
                    .build());
            log.info("product image deleted, objectKey={}", objectKey);
        } catch (Exception e) {
            log.error("product image delete failed, objectKey={}", objectKey, e);
        }
    }

    // ==================== 对象键与 URL ====================

    /**
     * 构建对象键：{@code products/{productId}/{skuId-or-main}/{uuid}.{ext}}。
     * productId 为 0 时用 {@code products/temp/...}——上传先行、商品尚未创建。
     */
    private String buildObjectKey(Long productId, Long skuId, String extension) {
        String productSegment = (productId == null || productId <= 0)
                ? "temp" : String.valueOf(productId);
        String skuSegment = skuId != null ? String.valueOf(skuId) : "main";
        String uuid = UUID.randomUUID().toString().replace("-", "");
        return String.format("products/%s/%s/%s.%s",
                productSegment, skuSegment, uuid, extension);
    }

    /** 公开 URL = publicDomain + "/" + objectKey */
    private String publicUrl(String objectKey) {
        String domain = props.getPublicDomain();
        if (domain.endsWith("/")) {
            domain = domain.substring(0, domain.length() - 1);
        }
        return domain + "/" + objectKey;
    }

    /**
     * 从 URL 提取对象键。
     * URL 形如 {@code http://cdn/bucket/products/1/main/xxx.jpg}——
     * 去掉 publicDomain 前缀得到 {@code products/1/main/xxx.jpg}。
     */
    private String extractObjectKey(String url) {
        String domain = props.getPublicDomain();
        if (domain.endsWith("/")) {
            domain = domain.substring(0, domain.length() - 1);
        }
        if (url.startsWith(domain + "/")) {
            return url.substring(domain.length() + 1);
        }
        // 兼容直接存对象键的情况（对象键不含 http 前缀）
        if (!url.startsWith("http")) {
            return url;
        }
        return null;
    }
}