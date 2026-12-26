package com.juny.mall.product.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.juny.mall.product.api.dto.response.ProductDetailResponse;
import com.juny.mall.product.api.dto.response.ProductPageResponse;
import com.juny.mall.product.application.command.ListProductCommand;
import com.juny.mall.product.infrastructure.persistence.po.ProductPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@Mapper
public interface ProductQueryMapper {

    IPage<ProductPO> selectPage(Page<ProductPO> page,
                                @Param("categoryId") Long categoryId,
                                @Param("status") String status,
                                @Param("keyword") String keyword);

    default ProductPageResponse selectPage(ListProductCommand cmd) {
        Page<ProductPO> page = new Page<>(cmd.pageNum(), cmd.pageSize());
        IPage<ProductPO> result = selectPage(page, cmd.categoryId(),
                cmd.status(), cmd.keyword());
        List<ProductDetailResponse> records = result.getRecords().stream()
                .map(this::toDetailResponse)
                .toList();
        return new ProductPageResponse(records, result.getTotal(),
                cmd.pageNum(), cmd.pageSize());
    }

    private ProductDetailResponse toDetailResponse(ProductPO po) {
        return new ProductDetailResponse(
                po.getId(), po.getProductName(), po.getCategoryId(),
                po.getCategoryPath(), po.getBrandName(), po.getStatus(),
                List.of(), // 列表而不返回 SKU 明细，避免 N+1 查询
                po.getCreatedAt(), po.getUpdatedAt(),
                po.getMainImage()
        );
    }
}
