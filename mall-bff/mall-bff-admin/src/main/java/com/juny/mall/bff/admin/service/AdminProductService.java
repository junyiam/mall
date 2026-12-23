package com.juny.mall.bff.admin.service;


import com.juny.mall.bff.admin.assembler.AdminProductRequestAssembler;
import com.juny.mall.bff.admin.assembler.AdminProductResponseAssembler;
import com.juny.mall.bff.admin.client.ProductApiClient;
import com.juny.mall.bff.admin.dto.request.*;
import com.juny.mall.bff.admin.dto.response.AdminProductDetailVO;
import com.juny.mall.bff.admin.dto.response.AdminProductPageVO;
import com.juny.mall.product.api.dto.request.*;
import com.juny.mall.product.api.dto.response.ProductDetailResponse;
import com.juny.mall.product.api.dto.response.ProductPageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdminProductService {

    private final ProductApiClient productApiClient;
    private final AdminProductRequestAssembler requestAssembler;
    private final AdminProductResponseAssembler responseAssembler;

    public AdminProductDetailVO create(AdminCreateProductRequest request) {
        CreateProductRequest createCommand = requestAssembler.toCreateCommand(request);
        ProductDetailResponse response = productApiClient.createProduct(createCommand);
        return responseAssembler.toVO(response);
    }

    public AdminProductDetailVO update(AdminUpdateProductRequest request) {
        UpdateProductRequest updateCommand = requestAssembler.toUpdateCommand(request);
        ProductDetailResponse response = productApiClient.updateProduct(updateCommand);
        return responseAssembler.toVO(response);
    }

    public void delete(AdminDeleteProductRequest request) {
        productApiClient.deleteProduct(new DeleteProductRequest(request.productId()));
    }

    public AdminProductDetailVO publish(AdminPublishProductRequest request) {
        ProductDetailResponse response = productApiClient.publishProduct(
                new PublishProductRequest(request.productId()));
        return responseAssembler.toVO(response);
    }

    public AdminProductDetailVO offShelf(AdminOffShelfProductRequest request) {
        ProductDetailResponse response = productApiClient.offShelfProduct(
                new OffShelfProductRequest(request.productId()));
        return responseAssembler.toVO(response);
    }

    public AdminProductDetailVO detail(Long productId) {
        ProductDetailResponse response = productApiClient.getProduct(
                new GetProductRequest(productId));
        return responseAssembler.toVO(response);
    }

    public AdminProductPageVO page(AdminListProductRequest request) {
        ListProductRequest listCommand = requestAssembler.toListCommand(request);
        ProductPageResponse response = productApiClient.listProducts(listCommand);
        return responseAssembler.toPageVO(response);
    }
}
