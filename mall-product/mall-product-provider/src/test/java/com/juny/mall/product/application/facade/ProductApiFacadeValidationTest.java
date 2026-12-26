package com.juny.mall.product.application.facade;

import com.juny.mall.comm.exception.BizException;
import com.juny.mall.product.api.dto.comm.SkuDTO;
import com.juny.mall.product.api.dto.request.CreateProductRequest;
import com.juny.mall.product.api.enums.ProductErrorCode;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductApiFacadeValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    private final ProductApiFacade facade = new ProductApiFacade(
            null, null, null, null, null, null, null, null, validator);

    @Test
    void createProduct_should_reject_negative_stock_for_dubbo_caller() {
        SkuDTO sku = new SkuDTO(null, "SKU", new BigDecimal("10.00"),
                null, null, -1, Map.of());
        CreateProductRequest request = new CreateProductRequest(
                "商品", 1L, null, List.of(sku), null);

        assertThatThrownBy(() -> facade.createProduct(request))
                .isInstanceOf(BizException.class)
                .satisfies(e -> assertThat(((BizException) e).getErrorCode())
                        .isEqualTo(ProductErrorCode.PRODUCT_PARAM_INVALID));
    }
}
