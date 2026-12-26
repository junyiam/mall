package com.juny.mall.bff.admin.controller.product;


import com.juny.mall.bff.admin.audit.AuditLog;
import com.juny.mall.bff.admin.dto.request.AdminBatchUpdateSkuRequest;
import com.juny.mall.bff.admin.dto.response.AdminBatchUpdateSkuVO;
import com.juny.mall.bff.admin.dto.response.AdminSkuStockVO;
import com.juny.mall.bff.admin.service.AdminProductSkuService;
import com.juny.mall.comm.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 后台商品 SKU 库存管理接口。
 * <p>
 * 权限点：{@code product:VIEW} 查 SKU 列表; {@code inventory:ADJUST} 批量修改。
 * Created by jun.Y on 2026/12/21
 */
@Tag(name = "商品SKU管理", description = "后台商品SKU接口")
@RestController
@RequestMapping("/api/admin/product")
@RequiredArgsConstructor
@Validated
public class AdminProductSkuController {

    private final AdminProductSkuService adminProductSkuService;

    /**
     * 查询某商品的所有 SKU 库存列表（不分页）。
     * 前端点击商品列表行的"SKU库存"按钮时调用。
     */
    @Operation(summary = "批量查询商品SKU", description = "批量查询商品SKU")
    @GetMapping("/{productId}/skus")
    @PreAuthorize("hasPermission('product', 'VIEW')")
    public ApiResponse<List<AdminSkuStockVO>> listSkus(
            @PathVariable @NotNull @Positive Long productId) {
        return ApiResponse.ok(adminProductSkuService.listSkus(productId));
    }

    /**
     * 批量修改同一商品下多个 SKU 的价格、库存、预警值。
     * 每个字段均可选——为 null 表示不修改。
     */
    @Operation(summary = "批量更新商品SKU", description = "批量更新商品SKU")
    @PostMapping("/skus/batch-update")
    @PreAuthorize("hasPermission('inventory','ADJUST')")
    @AuditLog(module = "PRODUCT_SKU", action = "BATCH_UPDATE",
    bizId = "#request.productId()")
    public ApiResponse<AdminBatchUpdateSkuVO> batchUpdate(
            @Valid @RequestBody AdminBatchUpdateSkuRequest request) {
        return ApiResponse.ok(adminProductSkuService.batchUpdate(request));
    }
}
