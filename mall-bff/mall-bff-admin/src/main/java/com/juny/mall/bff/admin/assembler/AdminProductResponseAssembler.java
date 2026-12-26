package com.juny.mall.bff.admin.assembler;


import com.juny.mall.bff.admin.dto.response.AdminProductDetailVO;
import com.juny.mall.bff.admin.dto.response.AdminProductPageVO;
import com.juny.mall.bff.admin.dto.response.AdminSkuVO;
import com.juny.mall.product.api.dto.response.ProductDetailResponse;
import com.juny.mall.product.api.dto.response.ProductPageResponse;
import com.juny.mall.product.api.dto.response.SkuDetailResponse;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/12
 */
@Component
public class AdminProductResponseAssembler {

    public AdminProductDetailVO toVO(ProductDetailResponse response) {
        if (response == null) return null;
        List<AdminSkuVO> skus = response.skus() == null ? List.of()
                : response.skus().stream().map(this::toSkuVO).toList();
        return new AdminProductDetailVO(
                response.productId(), response.productName(),
                response.categoryId(), response.categoryPath(),
                response.brandName(), response.status(),
                skus, response.createdAt(), response.updatedAt(),
                response.mainImage()
        );
    }

    public AdminProductPageVO toPageVO(ProductPageResponse response) {
        if (response == null) return null;
        List<AdminProductDetailVO> records = response.records() == null ? List.of()
                : response.records().stream().map(this::toVO).toList();
        return new AdminProductPageVO(
                records,
                response.total(),
                response.pageNum(),
                response.pageSize());
    }

    private AdminSkuVO toSkuVO(SkuDetailResponse sku) {
        return new AdminSkuVO(sku.skuId(), sku.skuName(), sku.price(),
                sku.marketPrice(), sku.skuImage(),
                sku.attributes(), sku.status());
    }
}
