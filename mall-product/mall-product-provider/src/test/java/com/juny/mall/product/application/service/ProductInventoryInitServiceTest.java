package com.juny.mall.product.application.service;

import com.juny.mall.comm.exception.BizException;
import com.juny.mall.product.api.dto.comm.CategoryDTO;
import com.juny.mall.product.api.dto.comm.SkuDTO;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.application.command.CreateProductCommand;
import com.juny.mall.product.application.command.UpdateProductCommand;
import com.juny.mall.product.application.port.CategoryQueryPort;
import com.juny.mall.product.application.port.generate.ProductNoPort;
import com.juny.mall.product.application.port.query.BrandQueryPort;
import com.juny.mall.product.application.port.event.ProductEventPublisher;
import com.juny.mall.product.domain.model.aggregate.Product;
import com.juny.mall.product.domain.model.aggregate.Sku;
import com.juny.mall.product.domain.model.enums.ProductStatus;
import com.juny.mall.product.domain.model.enums.SkuStatus;
import com.juny.mall.product.domain.model.valueobject.CategoryPath;
import com.juny.mall.product.domain.model.valueobject.Money;
import com.juny.mall.product.domain.model.valueobject.ProductId;
import com.juny.mall.product.domain.repository.ProductRepository;
import com.juny.mall.product.infrastructure.cache.ProductCacheRepository;
import com.juny.mall.product.infrastructure.id.SnowflakeIdGenerator;
import com.juny.mall.product.infrastructure.rpc.client.InventoryApiClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductInventoryInitServiceTest {

    @Mock ProductRepository productRepository;
    @Mock
    CategoryQueryPort categoryQueryPort;
    @Mock BrandQueryPort brandQueryPort;
    @Mock ProductCacheRepository cacheRepository;
    @Mock ProductEventPublisher eventPublisher;
    @Mock SnowflakeIdGenerator idGen;
    @Mock ProductNoPort noGen;
    @Mock InventoryApiClient inventoryApiClient;

    @InjectMocks ProductCreateAppService createService;
    @InjectMocks ProductUpdateAppService updateService;

    @Test
    void create_should_initialize_inventory_with_requested_stock() {
        when(categoryQueryPort.getById(1L)).thenReturn(new CategoryDTO(1L, "1", "分类"));
        when(noGen.nextProductNo()).thenReturn("P20261218000001");
        when(idGen.nextId()).thenReturn(11L, 1L);

        createService.createProduct(new CreateProductCommand(
                "商品", 1L, null, List.of(sku(null, "新SKU", "10.00", 10)), null));

        verify(inventoryApiClient).initializeStock(11L, 10, 0L);
    }

    @Test
    void update_should_keep_existing_sku_id_and_only_initialize_new_sku() {
        Sku existing = existingSku();
        LocalDateTime now = LocalDateTime.now();
        Product product = Product.reconstitute(
                new ProductId(1L), "P20261218000001", "商品", 1L,
                CategoryPath.of("1"), null, ProductStatus.OFF_SHELF,
                List.of(existing), now, now, null);
        when(productRepository.findById(new ProductId(1L))).thenReturn(Optional.of(product));
        when(idGen.nextId()).thenReturn(22L);

        updateService.updateProduct(new UpdateProductCommand(1L, "新名称", null, null,
                List.of(sku(11L, "旧SKU改价", "12.00", 999),
                        sku(null, "新增SKU", "20.00", 7)), null));

        ArgumentCaptor<Product> productCaptor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).update(productCaptor.capture());
        assertThat(productCaptor.getValue().getSkus())
                .extracting(Sku::getId)
                .containsExactly(11L, 22L);
        assertThat(productCaptor.getValue().getSkus().getFirst().getSkuCode())
                .isEqualTo("P20261218000001-000011");
        assertThat(productCaptor.getValue().getSkus().getFirst().getStatus())
                .isEqualTo(SkuStatus.OFF_SHELF);

        verify(inventoryApiClient).initializeStock(22L, 7, 0L);
        verify(inventoryApiClient, never()).initializeStock(11L, 999, 0L);
    }

    @Test
    void update_should_reject_legacy_payload_without_any_sku_id() {
        Product product = Product.reconstitute(
                new ProductId(1L), "P20261218000001", "商品", 1L,
                CategoryPath.of("1"), null, ProductStatus.OFF_SHELF,
                List.of(existingSku()), LocalDateTime.now(), LocalDateTime.now(), null);
        when(productRepository.findById(new ProductId(1L))).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> updateService.updateProduct(new UpdateProductCommand(
                1L, "旧页面编辑", null, null,
                List.of(sku(null, "旧SKU", "12.00", null)), null)))
                .isInstanceOf(BizException.class)
                .satisfies(e -> assertThat(((BizException) e).getErrorCode())
                        .isEqualTo(ProductErrorCode.SKU_ID_REQUIRED));

        verify(productRepository, never()).update(any());
        verify(inventoryApiClient, never())
                .initializeStock(anyLong(), anyInt(), any());
    }

    private Sku existingSku() {
        return Sku.reconstitute(11L, "P20261218000001-000011", "旧SKU",
                Money.of(new BigDecimal("10.00")), null, null,
                SkuStatus.OFF_SHELF, Map.of());
    }

    private SkuDTO sku(Long skuId, String name, String price, Integer stock) {
        return new SkuDTO(skuId, name, new BigDecimal(price), null,
                null, stock, Map.of("color", "black"));
    }
}
