package com.juny.mall.product.application.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.product.api.enums.ProductErrorCode;
import lombok.extern.slf4j.Slf4j;

import java.util.Set;

/**
 * 商品图片校验器。
 * <p>
 * 三重校验：
 * <ul>
 *   <li>扩展名白名单：jpg/jpeg/png/webp</li>
 *   <li>Content-Type 白名单：image/jpeg / image/png / image/webp</li>
 *   <li>文件魔数（magic number）校验：防止伪造 Content-Type 上传非图片文件</li>
 * </ul>
 * 大小校验由调用方（BFF 的 MultipartFile 或配置上限）完成。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
@Slf4j
public final class ProductImageValidator {

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp");

    private ProductImageValidator() {
    }

    /**
     * 校验图片的扩展名、Content-Type 与文件魔数。
     * 任何一项不通过抛 {@code PRODUCT_IMAGE_INVALID}（302005）。
     */
    public static void validate(byte[] bytes, String contentType, String extension) {
        if (bytes == null || bytes.length == 0) {
            throw new BizException(ProductErrorCode.PRODUCT_IMAGE_INVALID);
        }
        String ext = extension == null ? "" : extension.toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            log.warn("image extension not allowed: {}", extension);
            throw new BizException(ProductErrorCode.PRODUCT_IMAGE_INVALID);
        }
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            log.warn("image contentType not allowed: {}", contentType);
            throw new BizException(ProductErrorCode.PRODUCT_IMAGE_INVALID);
        }
        if (!matchesMagicNumber(bytes, ext)) {
            log.warn("image magic number mismatch, ext={}, contentType={}",
                    ext, contentType);
            throw new BizException(ProductErrorCode.PRODUCT_IMAGE_INVALID);
        }
    }

    /**
     * 文件魔数校验：
     * <ul>
     *   <li>JPEG：{@code FF D8 FF}</li>
     *   <li>PNG：{@code 89 50 4E 47}</li>
     *   <li>WEBP：{@code 52 49 46 46} 开头 + 偏移 8 处 {@code 57 45 42 50}</li>
     * </ul>
     */
    private static boolean matchesMagicNumber(byte[] bytes, String ext) {
        return switch (ext) {
            case "jpg", "jpeg" -> bytes.length >= 3
                    && (bytes[0] & 0xFF) == 0xFF
                    && (bytes[1] & 0xFF) == 0xD8
                    && (bytes[2] & 0xFF) == 0xFF;
            case "png" -> bytes.length >= 4
                    && (bytes[0] & 0xFF) == 0x89
                    && (bytes[1] & 0xFF) == 0x50
                    && (bytes[2] & 0xFF) == 0x4E
                    && (bytes[3] & 0xFF) == 0x47;
            case "webp" -> bytes.length >= 12
                    && (bytes[0] & 0xFF) == 0x52
                    && (bytes[1] & 0xFF) == 0x49
                    && (bytes[2] & 0xFF) == 0x46
                    && (bytes[3] & 0xFF) == 0x46
                    && (bytes[8] & 0xFF) == 0x57
                    && (bytes[9] & 0xFF) == 0x45
                    && (bytes[10] & 0xFF) == 0x42
                    && (bytes[11] & 0xFF) == 0x50;
            default -> false;
        };
    }
}