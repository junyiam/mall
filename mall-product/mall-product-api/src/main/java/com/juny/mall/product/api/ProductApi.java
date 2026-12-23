package com.juny.mall.product.api;


import com.juny.mall.product.api.dto.request.*;
import com.juny.mall.product.api.dto.response.BatchUpdatePriceResponse;
import com.juny.mall.product.api.dto.response.ListAdminSkusResponse;
import com.juny.mall.product.api.dto.response.ProductDetailResponse;
import com.juny.mall.product.api.dto.response.ProductPageResponse;

/**
 * 商品域 Dubbo 契约。
 *
 * <p>方法级治理参数（timeout/retries）统一声明在实现类
 * {@code ProductApiFacade} 的 {@code @DubboService(methods = @Method(...))} 上。
 * 接口方法上不放 Dubbo 注解——{@code @DubboService} 只在实现类上被 Dubbo 扫描，
 * 标注在接口方法上的同名注解不会生效。
 *
 * Created by jun.Y on 2026/12/10
 */
public interface ProductApi {

    ProductDetailResponse createProduct(CreateProductRequest request);

    ProductDetailResponse updateProduct(UpdateProductRequest request);

    void deleteProduct(DeleteProductRequest request);

    ProductDetailResponse publishProduct(PublishProductRequest request);

    ProductDetailResponse offShelfProduct(OffShelfProductRequest request);

    ProductDetailResponse getProduct(GetProductRequest request);

    ProductPageResponse listProducts(ListProductRequest request);

    ListAdminSkusResponse listAdminSkus(ListAdminSkusRequest request);

    BatchUpdatePriceResponse batchUpdatePrice(BatchUpdatePriceRequest request);
}
