package com.juny.mall.product.application.command;

import com.juny.mall.product.api.dto.comm.SkuDTO;

import java.util.List;

/**
 * 更新商品命令。
 * 由 ProductApiConverter 从 UpdateProductRequest 转换而来。
 * 校验已在 API 层通过 @Valid 完成，此处不再重复声明 Jakarta Validation 注解。
 * <p>
 * 所有字段均为可选，null 表示不修改该字段（部分更新语义）。
 * - productName 为 null：不修改商品名称
 * - brandId 为 null：不修改品牌关联
 * - categoryId 为 null：不修改类目
 * - skus 为 null：不修改 SKU 列表；非 null 时全量替换
 * <p>
 * 注意：清除品牌或清空 SKU 应通过独立接口，不可用 null 表达。
 * <p>
 * Created by jun.Y on 2026/12/11
 */
public record UpdateProductCommand(
        Long productId,
        String productName,
        Long categoryId,
        Long brandId,
        List<SkuDTO> skus,
        String mainImage
) {
    public UpdateProductCommand {
        if (productId == null || productId <= 0) {
            throw new IllegalArgumentException("productId must be positive");
        }
    }
}
