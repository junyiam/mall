package com.juny.mall.bff.admin.controller.product;


import com.juny.mall.bff.admin.client.CategoryApiClient;
import com.juny.mall.bff.admin.dto.request.AdminListCategoriesRequest;
import com.juny.mall.bff.admin.dto.response.AdminCategoryNodeVO;
import com.juny.mall.comm.api.ApiResponse;
import com.juny.mall.product.api.dto.response.CategoryNodeResponse;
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
 * 后台类目管理接口。
 * <p>
 * <b>三级懒加载</b>：前端点击一级类目 → 传 {@code parentId=一级ID}
 * 查二级；点击二级类目 → 传 {@code parentId=二级ID} 查三级。
 * <b>权限</b>：{@code product:VIEW}——类目是商品管理的一部分，
 * 有商品查看权限的管理员即可查询类目树。
 * <b>不缓存到 BFF</b>：类目查询是只读的，Provider 侧的 Caffeine 缓存
 * 已经足够——BFF 不需要再加一层缓存，避免两层缓存的失效协调复杂度。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
@Tag(name = "商品类目管理", description = "商品类目管理接口")
@RestController
@RequestMapping("/api/admin/category")
@RequiredArgsConstructor
public class AdminCategoryController {

    private final CategoryApiClient categoryApiClient;

    /**
     * 查询某父类目下的直接子类目列表。
     * <p>
     * 用法：
     * <ul>
     *   <li>{@code GET /api/admin/category/list}——parentId 默认 0，查一级类目</li>
     *   <li>{@code GET /api/admin/category/list?parentId=11}——查二级类目</li>
     *   <li>{@code GET /api/admin/category/list?parentId=111}——查三级类目</li>
     * </ul>
     * 后台 {@code includeDisabled} 默认 true——管理员看全部类目含禁用。
     */
    @Operation(summary = "查询父类目下直接子类目列表", description = "查询父类目下直接子类目列表")
    @GetMapping("/list")
    @PreAuthorize("hasPermission('product', 'VIEW')")
    public ApiResponse<List<AdminCategoryNodeVO>> list(
            @Valid AdminListCategoriesRequest request) {
        List<CategoryNodeResponse> nodes = categoryApiClient.listCategories(
                request.parentId(), Boolean.TRUE.equals(request.includeDisabled()));
        List<AdminCategoryNodeVO> vos = nodes.stream()
                .map(this::toVO)
                .toList();
        return ApiResponse.ok(vos);
    }

    private AdminCategoryNodeVO toVO(CategoryNodeResponse node) {
        return new AdminCategoryNodeVO(
                node.categoryId(), node.parentId(), node.categoryName(),
                node.level(), node.path(), node.icon(),
                node.sort(), node.status());
    }
}
