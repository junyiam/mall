package com.juny.mall.product.application.facade;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.product.api.ProductApi;
import com.juny.mall.product.api.dto.request.*;
import com.juny.mall.product.api.dto.response.*;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.application.assembler.ProductApiConverter;
import com.juny.mall.product.application.command.CreateProductCommand;
import com.juny.mall.product.application.command.ListProductCommand;
import com.juny.mall.product.application.command.UpdateProductCommand;
import com.juny.mall.product.application.service.*;
import com.juny.mall.product.domain.exception.ProductDomainException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;
import org.apache.dubbo.config.annotation.Method;
import org.slf4j.MDC;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import java.util.Set;
import java.util.function.Supplier;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
// 类级默认：写操作 3000ms、不重试；两个查询方法用 @Method 覆盖为 1000ms 且允许一次重试。
// @Method 不支持 cluster 属性，类级不强制 failfast：写操作 retries=0 只发起一次调用，
// 消费方仍可通过 @DubboReference 显式指定 cluster（bff-admin 即如此配置）。
@DubboService(
        version = "1.0.0",
        timeout = 3000,
        retries = 0,
        methods = {
                @Method(name = "getProduct", timeout = 1000, retries = 1),
                @Method(name = "listProducts", timeout = 1000, retries = 1)
        }
)
@RequiredArgsConstructor
@Slf4j
public class ProductApiFacade implements ProductApi {

    private final ProductCreateAppService createAppService;
    private final ProductUpdateAppService updateAppService;
    private final ProductDeleteAppService deleteAppService;
    private final ProductQueryAppService queryAppService;
    private final ProductPublishAppService publishAppService;
    private final ProductAdminSkuAppService adminSkuService;
    private final ProductImageAppService imageService;
    private final ProductApiConverter apiConverter;
    private final Validator validator;

    // ==================== 写操作 ====================

    @Override
    public ProductDetailResponse createProduct(CreateProductRequest request) {
        requireRequest(request, "createProduct");
        return execute("createProduct", request.productName(), () -> {
            CreateProductCommand command = apiConverter.toCreateCommand(request);
            return createAppService.createProduct(command);
        });
    }

    @Override
    public ProductDetailResponse updateProduct(UpdateProductRequest request) {
        requireRequest(request, "updateProduct");
        return execute("updateProduct", request.productId(), () -> {
            UpdateProductCommand command = apiConverter.toUpdateCommand(request);
            return updateAppService.updateProduct(command);
        });
    }

    @Override
    public void deleteProduct(DeleteProductRequest request) {
        requireRequest(request, "deleteProduct");
        execute("deleteProduct", request.productId(), () -> {
            deleteAppService.deleteProduct(request.productId());
            return null;
        });
    }

    @Override
    public ProductDetailResponse publishProduct(PublishProductRequest request) {
        requireRequest(request, "publishProduct");
        return execute("publishProduct", request.productId(),
                () -> publishAppService.publish(request.productId()));
    }

    @Override
    public ProductDetailResponse offShelfProduct(OffShelfProductRequest request) {
        requireRequest(request, "offShelfProduct");
        return execute("offShelfProduct", request.productId(),
                () -> publishAppService.offShelf(request.productId()));
    }

    // ==================== 读操作 ====================

    @Override
    public ProductDetailResponse getProduct(GetProductRequest request) {
        requireRequest(request, "getProduct");
        return execute("getProduct", request.productId(),
                () -> queryAppService.getProduct(request.productId()));
    }

    @Override
    public SkuDetailResponse getSku(GetSkuRequest request) {
        requireRequest(request, "getSku");
        return execute("getSku", request.skuId(),
                () -> queryAppService.getSku(request.skuId()));
    }

    @Override
    public ProductPageResponse listProducts(ListProductRequest request) {
        requireRequest(request, "listProducts");
        return execute("listProducts", null, () -> {
            ListProductCommand command = apiConverter.toListCommand(request);
            return queryAppService.listProducts(command);
        });
    }

    // ==================== 统一异常翻译模板 ====================

    private <T> T execute(String operation, Object bizKey, Supplier<T> action) {
        try {
            return action.get();
        } catch (BizException | SystemException e) {
            throw e;
        } catch (ProductDomainException e) {
            log.warn("domain exception in {}, bizKey={}, msg={}",
                    operation, bizKey, e.getMessage());
            throw new BizException(ProductErrorCode.PRODUCT_STATUS_INVALID);
        } catch (IllegalArgumentException e) {
            log.warn("illegal argument in {}, bizKey={}, msg={}",
                    operation, bizKey, e.getMessage());
            throw new BizException(ProductErrorCode.PRODUCT_PARAM_INVALID);
        } catch (Exception e) {
            log.error("unexpected exception in {}, bizKey={}, traceId={}",
                    operation, bizKey, MDC.get("traceId"), e);
            throw new SystemException(ProductErrorCode.PRODUCT_DB_ERROR, e);
        }
    }

    private void requireRequest(Object request, String operation) {
        if (request == null) {
            log.warn("null request in {}", operation);
            throw new BizException(ProductErrorCode.PRODUCT_PARAM_INVALID);
        }
        // Dubbo 直连不经过 BFF 的 Bean Validation，必须在 Provider 入口再次校验
        Set<ConstraintViolation<Object>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            ConstraintViolation<Object> violation = violations.iterator().next();
            throw new BizException(ProductErrorCode.PRODUCT_PARAM_INVALID,
                    violation.getPropertyPath() + " " + violation.getMessage());
        }
    }

    @Override
    public ListAdminSkusResponse listAdminSkus(ListAdminSkusRequest request) {
        requireRequest(request, "listAdminSkus");
        return execute("listAdminSkus", request.productId(),
                () -> adminSkuService.listAdminSKus(request));
    }

    @Override
    public BatchUpdatePriceResponse batchUpdatePrice(BatchUpdatePriceRequest request) {
        requireRequest(request, "batchUpdatePrice");
        return execute("batchUpdatePrice", request.productId(),
                () -> adminSkuService.batchUpdatePrice(request));
    }

    @Override
    public UploadProductImageResponse uploadProductImage(UploadProductImageRequest request) {
        requireRequest(request, "uploadProductImage");
        return execute("uploadProductImage", request.productId(),
                () -> imageService.upload(request));
    }

    @Override
    public PresignUploadResponse presignProductImage(PresignUploadRequest request) {
        requireRequest(request, "presignProductImage");
        return execute("presignProductImage", request.productId(),
                () -> imageService.presign(request));
    }
}
