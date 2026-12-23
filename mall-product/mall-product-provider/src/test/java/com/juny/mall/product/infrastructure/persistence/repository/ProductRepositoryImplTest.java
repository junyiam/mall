package com.juny.mall.product.infrastructure.persistence.repository;

import com.juny.mall.product.domain.model.aggregate.Product;
import com.juny.mall.product.domain.model.aggregate.Sku;
import com.juny.mall.product.infrastructure.persistence.converter.ProductPoConverter;
import com.juny.mall.product.infrastructure.persistence.mapper.ProductMapper;
import com.juny.mall.product.infrastructure.persistence.mapper.SkuMapper;
import com.juny.mall.product.infrastructure.persistence.po.ProductPO;
import com.juny.mall.product.infrastructure.persistence.po.SkuPO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ProductRepositoryImpl 新建/更新拆分后的持久化行为测试。
 * Created by jun.Y on 2026/12/17
 */
@ExtendWith(MockitoExtension.class)
class ProductRepositoryImplTest {

    @Mock ProductMapper productMapper;
    @Mock SkuMapper skuMapper;
    @Mock ProductPoConverter converter;
    @InjectMocks ProductRepositoryImpl repository;

    @Mock Product product;
    @Mock Sku sku;

    @Test
    void saveInsertsProductAndAllSkusWithoutExistenceCheck() {
        ProductPO productPO = productPO(100L);
        SkuPO skuPO = skuPO(1L);
        when(converter.toPO(product)).thenReturn(productPO);
        when(product.getSkus()).thenReturn(List.of(sku));
        when(converter.toSkuPO(sku)).thenReturn(skuPO);

        repository.save(product);

        verify(productMapper).insert(productPO);
        verify(productMapper, never()).selectById(any());
        verify(productMapper, never()).updateById(any(ProductPO.class));
        verify(skuMapper).insert(skuPO);
    }

    @Test
    void updateUpdatesExistingSkusInsteadOfDeletingAndReinsertingThem() {
        ProductPO productPO = productPO(100L);
        stubCurrentProductVersion(100L, 3);
        SkuPO existing = skuPO(1L);
        existing.setVersion(7);
        SkuPO converted = skuPO(1L);
        when(converter.toPO(product)).thenReturn(productPO);
        when(skuMapper.selectList(any())).thenReturn(List.of(existing));
        when(product.getSkus()).thenReturn(List.of(sku));
        when(sku.getId()).thenReturn(1L);
        when(converter.toSkuPO(sku)).thenReturn(converted);

        repository.update(product);

        verify(productMapper).updateById(productPO);
        assertEquals(3, productPO.getVersion());
        verify(skuMapper).updateById(converted);
        assertEquals(7, converted.getVersion());
        verify(skuMapper, never()).insert(any(SkuPO.class));
        verify(skuMapper, never()).deleteById(anyLong());
    }

    @Test
    void updateDeletesRemovedSkuAndInsertsReplacement() {
        ProductPO productPO = productPO(100L);
        stubCurrentProductVersion(100L, 3);
        SkuPO oldSku = skuPO(1L);
        SkuPO newSku = skuPO(2L);
        when(converter.toPO(product)).thenReturn(productPO);
        when(skuMapper.selectList(any())).thenReturn(List.of(oldSku));
        when(product.getSkus()).thenReturn(List.of(sku));
        when(sku.getId()).thenReturn(2L);
        when(converter.toSkuPO(sku)).thenReturn(newSku);

        repository.update(product);

        verify(skuMapper).deleteById(1L);
        verify(skuMapper).insert(newSku);
        verify(skuMapper, never()).updateById(newSku);
    }

    private void stubCurrentProductVersion(Long id, int version) {
        ProductPO current = productPO(id);
        current.setVersion(version);
        when(productMapper.selectById(id)).thenReturn(current);
    }

    private ProductPO productPO(Long id) {
        ProductPO po = new ProductPO();
        po.setId(id);
        return po;
    }

    private SkuPO skuPO(Long id) {
        SkuPO po = new SkuPO();
        po.setId(id);
        return po;
    }
}
