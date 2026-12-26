package com.juny.mall.bff.admin.controller.product;


import com.juny.mall.bff.admin.client.BrandApiClient;
import com.juny.mall.bff.admin.dto.request.AdminListBrandsRequest;
import com.juny.mall.bff.admin.dto.response.AdminBrandNodeVO;
import com.juny.mall.comm.api.ApiResponse;
import com.juny.mall.product.api.dto.response.BrandNodeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台品牌管理接口（不分页）。
 * <p>
 * <b>权限</b>：{@code product:VIEW}——品牌是商品管理的一部分，
 * 有商品查看权限的管理员即可查询品牌列表（商品表单的品牌选择器同样使用本接口）。
 * <b>不缓存到 BFF</b>：品牌查询是只读的，Provider 侧的 Caffeine 缓存
 * （30 分钟）已经足够，BFF 不再加缓存层。
 * <p>
 * 接口格式与 {@link AdminCategoryController} 保持一致。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
@Tag(name = "商品品牌管理", description = "商品品牌查询接口")
@RestController
@RequestMapping("/api/admin/brand")
@RequiredArgsConstructor
public class AdminBrandController {

    private final BrandApiClient brandApiClient;

    /**
     * 查询品牌列表（不分页）。
     * <p>
     * {@code GET /api/admin/brand/list}——{@code includeDisabled} 缺省为 true，
     * 后台返回全部品牌（含禁用）；只看启用品牌传 {@code ?includeDisabled=false}。
     */
    @Operation(summary = "查询品牌列表（不分页）", description = "查询全部品牌，默认包含禁用品牌")
    @GetMapping("/list")
    @PreAuthorize("hasPermission('product', 'VIEW')")
    public ApiResponse<List<AdminBrandNodeVO>> list(
            @Valid AdminListBrandsRequest request) {
        List<BrandNodeResponse> brands = brandApiClient.listBrands(
                Boolean.TRUE.equals(request.includeDisabled()));
        List<AdminBrandNodeVO> vos = brands.stream()
                .map(this::toVO)
                .toList();
        return ApiResponse.ok(vos);
    }

    private AdminBrandNodeVO toVO(BrandNodeResponse brand) {
        return new AdminBrandNodeVO(
                brand.brandId(), brand.brandName(), brand.logo(), brand.status());
    }
}
