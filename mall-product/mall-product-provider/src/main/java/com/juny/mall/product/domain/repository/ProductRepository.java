package com.juny.mall.product.domain.repository;


import com.juny.mall.product.domain.model.aggregate.Product;
import com.juny.mall.product.domain.model.valueobject.ProductId;

import java.util.Optional;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public interface ProductRepository {

    /**
     * 新建商品及其全部 SKU。调用方需保证商品 ID 尚未落库。
     */
    void save(Product product);

    /**
     * 更新商品主表，并按 SKU ID 差异更新 SKU：
     * 已存在的更新、新增的插入、已从聚合移除的逻辑删除。
     */
    void update(Product product);

    Optional<Product> findById(ProductId id);

    boolean existsByProductNo(String productNo);
}
