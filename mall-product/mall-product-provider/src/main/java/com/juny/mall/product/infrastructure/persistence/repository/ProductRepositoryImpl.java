package com.juny.mall.product.infrastructure.persistence.repository;


import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.juny.mall.product.domain.model.aggregate.Product;
import com.juny.mall.product.domain.model.valueobject.ProductId;
import com.juny.mall.product.domain.repository.ProductRepository;
import com.juny.mall.product.infrastructure.persistence.converter.ProductPoConverter;
import com.juny.mall.product.infrastructure.persistence.mapper.ProductMapper;
import com.juny.mall.product.infrastructure.persistence.mapper.SkuMapper;
import com.juny.mall.product.infrastructure.persistence.po.ProductPO;
import com.juny.mall.product.infrastructure.persistence.po.SkuPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@Repository
@RequiredArgsConstructor
public class ProductRepositoryImpl implements ProductRepository {

    private final ProductMapper productMapper;
    private final SkuMapper skuMapper;
    private final ProductPoConverter converter;

    @Override
    public void save(Product product) {
        ProductPO productPO = converter.toPO(product);
        productMapper.insert(productPO);
        insertSkus(product, productPO.getId());
    }

    @Override
    public void update(Product product) {
        ProductPO productPO = converter.toPO(product);
        // 领域聚合不持有 version，更新前回填当前版本，乐观锁拦截器才会执行
        // SET version = version + 1；若期间有并发更新，updateById 返回 0。
        ProductPO current = productMapper.selectById(productPO.getId());
        if (current != null) {
            productPO.setVersion(current.getVersion());
        }
        productMapper.updateById(productPO);
        reconcileSkus(product, productPO.getId());
    }

    /**
     * 新建场景：全部 SKU 直接插入。
     */
    private void insertSkus(Product product, Long productId) {
        product.getSkus().forEach(sku -> {
            SkuPO skuPO = converter.toSkuPO(sku);
            skuPO.setProductId(productId);
            skuMapper.insert(skuPO);
        });
    }

    /**
     * 更新场景：按 SKU ID 做增改删差异，避免“全部逻辑删除后重新插入相同 ID”
     * 造成主键冲突，也避免上下架等只改状态的操作重建全部 SKU。
     */
    private void reconcileSkus(Product product, Long productId) {
        List<SkuPO> existing = skuMapper.selectList(
                Wrappers.<SkuPO>lambdaQuery().eq(SkuPO::getProductId, productId));
        Map<Long, SkuPO> existingById = existing.stream()
                .collect(Collectors.toMap(SkuPO::getId, Function.identity()));
        Set<Long> currentIds = product.getSkus().stream()
                .map(sku -> sku.getId())
                .collect(Collectors.toSet());

        // 已从聚合中移除的旧 SKU：@TableLogic 执行逻辑删除
        existing.stream()
                .filter(old -> !currentIds.contains(old.getId()))
                .forEach(old -> skuMapper.deleteById(old.getId()));

        product.getSkus().forEach(sku -> {
            SkuPO skuPO = converter.toSkuPO(sku);
            skuPO.setProductId(productId);
            SkuPO oldSku = existingById.get(sku.getId());
            if (oldSku != null) {
                // 同上：回填 DB 当前版本，使 SKU 的 @Version 正常递增
                skuPO.setVersion(oldSku.getVersion());
                skuMapper.updateById(skuPO);
            } else {
                skuMapper.insert(skuPO);
            }
        });
    }

    @Override
    public Optional<Product> findById(ProductId id) {
        ProductPO po = productMapper.selectById(id.value());
        if (po == null || po.getDeleted() == 1) return Optional.empty();
        List<SkuPO> skuPOs = skuMapper.selectList(
                Wrappers.<SkuPO>lambdaQuery().eq(SkuPO::getProductId, id.value()));
        return Optional.of(converter.toDomain(po, skuPOs));
    }

    @Override
    public boolean existsByProductNo(String productNo) {
        return productMapper.selectCount(Wrappers.<ProductPO>lambdaQuery()
                .eq(ProductPO::getProductNo, productNo)) > 0;
    }
}
