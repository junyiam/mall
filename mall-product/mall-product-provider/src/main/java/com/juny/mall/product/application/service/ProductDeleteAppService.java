package com.juny.mall.product.application.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.application.port.event.ProductEventPublisher;
import com.juny.mall.product.domain.model.aggregate.Product;
import com.juny.mall.product.domain.model.valueobject.ProductId;
import com.juny.mall.product.domain.repository.ProductRepository;
import com.juny.mall.product.infrastructure.cache.ProductCacheRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductDeleteAppService {

    private final ProductRepository productRepository;
    private final ProductCacheRepository cacheRepository;
    private final ProductEventPublisher eventPublisher;

    @Transactional(rollbackFor = Exception.class)
    public void deleteProduct(Long productId) {
        // 1. 加载商品，不存在则拋 202001
        Product product = productRepository.findById(new ProductId(productId))
                .orElseThrow(() -> new BizException(ProductErrorCode.PRODUCT_NOT_FOUND));

        // 2. 聚合根校验状态（在售商品拒绝删除，拋 202010）
        product.markDeleted();

        // 3. 落库：聚合状态置为 DELETED 后更新商品主表
        productRepository.update(product);

        // 4. 缓存失效 + 事件发布
        cacheRepository.evict(productId);
        eventPublisher.publishProductDeleted(productId);
    }
}
