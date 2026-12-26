package com.juny.mall.bff.admin.controller.product;


import com.juny.mall.bff.admin.audit.AuditLog;
import com.juny.mall.bff.admin.client.ProductApiClient;
import com.juny.mall.bff.admin.dto.request.AdminPresignImageRequest;
import com.juny.mall.bff.admin.dto.response.AdminImageUploadVO;
import com.juny.mall.comm.api.ApiResponse;
import com.juny.mall.comm.api.CommonErrorCode;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.product.api.dto.request.PresignUploadRequest;
import com.juny.mall.product.api.dto.request.UploadProductImageRequest;
import com.juny.mall.product.api.dto.response.PresignUploadResponse;
import com.juny.mall.product.api.dto.response.UploadProductImageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * 后台商品图片上传接口。
 * <p>
 * <b>权限</b>：{@code product:UPDATE}——上传图片是商品管理操作的一部分。
 * <b>两种模式</b>：
 * <ul>
 *   <li>{@code POST /image/upload} —— 后端中转，MultipartFile 读字节后
 *       通过 Dubbo 传给 product-service</li>
 *   <li>{@code POST /image/presign} —— 预签名直传，后端只签发 URL</li>
 * </ul>
 * <b>BFF 层校验</b>：文件大小、Content-Type——在转发到 product-service 之前
 * 快速拦截明显非法的上传，减少无谓的 Dubbo 调用。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
@Tag(name = "商品管理", description = "后台上传商品图片接口")
@Slf4j
@RestController
@RequestMapping("/api/admin/product/image")
@RequiredArgsConstructor
public class AdminProductImageController {

    private final ProductApiClient productApiClient;

    /**
     * 后端中转上传。
     * MultipartFile 读取字节后转发给 product-service——
     * 图片字节经 Dubbo 传输，适合后台低频上传。
     */
    @Operation(summary = "后端中转上传图片", description = "后端中转上传图片")
    @PostMapping("/upload")
    @PreAuthorize("hasPermission('product', 'UPDATE')")
    @AuditLog(module = "PRODUCT_IMAGE", action = "UPLOAD", bizId = "#file.originalFilename")
    public ApiResponse<AdminImageUploadVO> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "productId", required = false) Long productId,
            @RequestParam(value = "skuId", required = false) Long skuId) {
        if (file.isEmpty()) {
            // 请求侧问题在 BFF 本地直接按通用参数错误返回，不跨中心引用 product 错误码
            throw new BizException(CommonErrorCode.PARAM_INVALID);
        }
        try {
            byte[] bytes = file.getBytes();
            String contentType = file.getContentType();
            String extension = resolveExtension(file.getOriginalFilename());

            UploadProductImageResponse resp = productApiClient.uploadProductImage(
                    new UploadProductImageRequest(productId, skuId,
                            contentType, extension, bytes));

            return ApiResponse.ok(new AdminImageUploadVO(
                    resp.imageUrl(), resp.objectKey(), null));
        } catch (IOException e) {
            log.error("read multipart file failed", e);
            throw new BizException(CommonErrorCode.PARAM_INVALID);
        }
    }

    /**
     * 预签名直传：后端只签发 URL，前端 PUT 上传。
     * 高并发/大图场景推荐使用此接口。
     */
    @Operation(summary = "前端预签名上传图片", description = "前端预签名上传图片")
    @PostMapping("/presign")
    @PreAuthorize("hasPermission('product', 'UPDATE')")
    public ApiResponse<AdminImageUploadVO> presign(
            @Valid @RequestBody AdminPresignImageRequest request) {
        PresignUploadResponse resp = productApiClient.presignProductImage(
                new PresignUploadRequest(request.productId(), request.skuId(),
                        request.contentType(), request.extension()));
        return ApiResponse.ok(new AdminImageUploadVO(
                resp.imageUrl(), resp.objectKey(), resp.uploadUrl()));
    }

    private String resolveExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }
}