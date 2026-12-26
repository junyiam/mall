package com.juny.mall.bff.admin.controller.product;


import com.juny.mall.bff.admin.audit.AuditLog;
import com.juny.mall.bff.admin.dto.request.*;
import com.juny.mall.bff.admin.dto.response.AdminProductDetailVO;
import com.juny.mall.bff.admin.dto.response.AdminProductPageVO;
import com.juny.mall.bff.admin.service.AdminProductService;
import com.juny.mall.comm.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@Tag(name = "商品管理", description = "后台商品 CRUD 接口")
@RestController
@RequestMapping("/api/admin/product")
@RequiredArgsConstructor
@Validated
@Slf4j
public class AdminProductController {

    private final AdminProductService adminProductService;

    @Operation(summary = "创建商品", description = "创建一个新的商品 SPU 及其 SKU")
    @PostMapping("/create")
    @PreAuthorize("hasPermission('product', 'CREATE')")
    @AuditLog(module = "PRODUCT", action = "CREATE", bizId = "#request.productName()")
    public ApiResponse<AdminProductDetailVO> create(
            @Valid @RequestBody AdminCreateProductRequest request) {
        return ApiResponse.ok(adminProductService.create(request));
    }

    @Operation(summary = "更新商品", description = "部分更新商品基础信息或全量替换 SKU")
    @PostMapping("/update")
    @PreAuthorize("hasPermission('product', 'UPDATE')")
    @AuditLog(module = "PRODUCT", action = "UPDATE", bizId = "#request.productId()")
    public ApiResponse<AdminProductDetailVO> update(@Valid @RequestBody AdminUpdateProductRequest request) {
        return ApiResponse.ok(adminProductService.update(request));
    }

    @Operation(summary = "删除商品", description = "删除商品")
    @PostMapping("/delete")
    @PreAuthorize("hasPermission('product', 'DELETE')")
    @AuditLog(module = "PRODUCT", action = "DELETE", bizId = "#request.productId()")
    public ApiResponse<Void> delete(@Valid @RequestBody AdminDeleteProductRequest request) {
        adminProductService.delete(request);
        return ApiResponse.ok(null);
    }

    @Operation(summary = "上架商品", description = "上架商品")
    @PostMapping("/publish")
    @PreAuthorize("hasPermission('product', 'PUBLISH')")
    @AuditLog(module = "PRODUCT", action = "PUBLISH", bizId = "#request.productId()")
    public ApiResponse<AdminProductDetailVO> publish(
            @Valid @RequestBody AdminPublishProductRequest request) {
        log.debug("admin publish product, productId={}", request.productId());
        return ApiResponse.ok(adminProductService.publish(request));
    }

    @Operation(summary = "下架商品", description = "下架商品")
    @PostMapping("/off-shelf")
    @PreAuthorize("hasPermission('product', 'OFF_SHELF')")
    @AuditLog(module = "PRODUCT", action = "OFF_SHELF", bizId = "#request.productId()")
    public ApiResponse<AdminProductDetailVO> offShelf(
            @Valid @RequestBody AdminOffShelfProductRequest request) {
        log.debug("admin off shelf product, productId={}", request.productId());
        return ApiResponse.ok(adminProductService.offShelf(request));
    }

    @Operation(summary = "查询商品详情", description = "查询商品详情信息")
    @GetMapping("/detail")
    @PreAuthorize("hasPermission('product', 'VIEW')")
    public ApiResponse<AdminProductDetailVO> detail(@RequestParam @NotNull @Positive Long productId) {
        return ApiResponse.ok(adminProductService.detail(productId));
    }

    @Operation(summary = "分页查询商品", description = "分页查询商品详情信息")
    @GetMapping("/page")
    @PreAuthorize("hasPermission('product', 'VIEW')")
    public ApiResponse<AdminProductPageVO> page(@Valid AdminListProductRequest request) {
        log.debug("admin product page query, categoryId={}, status={}, keyword={}, pageNum={}, pageSize={}",
                request.categoryId(), request.status(), request.keyword(), request.pageNum(), request.pageSize());
        return ApiResponse.ok(adminProductService.page(request));
    }
}
