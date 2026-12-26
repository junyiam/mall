package com.juny.mall.product.infrastructure.storage;


import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * RustFS 对象存储配置。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
@Data
@ConfigurationProperties(prefix = "mall.storage.rustfs")
public class RustFSProperties {

    /**
     * S3 API 端点，如 http://mall-rustfs:9000
     */
    private String endpoint;

    /**
     * 访问密钥，通过 K8s Secret 或环境变量注入
     */
    private String accessKey;

    /**
     * 密钥，通过 K8s Secret 或环境变量注入
     */
    private String secretKey;

    /**
     * 商品图片桶名
     */
    private String bucket = "mall-product-images";

    /**
     * 对外访问域名（CDN 或 RustFS 直连地址前缀）。
     * 落库的 URL = publicDomain + "/" + objectKey。
     */
    private String publicDomain;

    /**
     * 预签名上传 URL 有效期（分钟）
     */
    private long presignMinutes = 15;

    /**
     * 单张图片最大字节数，默认 5MB
     */
    private long maxImageBytes = 5 * 1024 * 1024L;
}
