package com.juny.mall.product.application.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.product.api.dto.response.ProductDetailResponse;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.application.assembler.ProductAssembler;
import com.juny.mall.product.application.port.ProductEventPublisher;
import com.juny.mall.product.domain.model.aggregate.Product;
import com.juny.mall.product.domain.model.enums.ProductStatus;
import com.juny.mall.product.domain.model.valueobject.ProductId;
import com.juny.mall.product.domain.repository.ProductRepository;
import com.juny.mall.product.infrastructure.cache.ProductCacheRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * 商品上下架构用例。
 * <p>
 * 幂等策略：
 * <ul>
 *     <li>上架：商品已是 ON_SHELF，直接返回成功，不重复触发领域事件</li>
 *     <li>下架：商品已是 OFF_SHELF，直接返回成功，不重复触发领域事件</li>
 * </ul>
 * 其他非法状态（如已删除商品上架、草稿商品下架）由领域层抛
 * {@code InvalidStatusTransitionException}，应用层翻译为业务错误码。
 * <p>
 * 状态检查和状态转换在同一事务 内完成，
 * 并发上架/下架时由{@code ProductPO.version} 乐观锁保证只能有一个成功。
 * <p>
 * Created by jun.Y on 2026/12/17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductPublishAppService {

    private final ProductRepository productRepository;
    private final ProductCacheRepository cacheRepository;
    private final ProductEventPublisher eventPublisher;

    /**
     * 上架商品。
     * 商品已是 ON_SHELF 时幂等返回成功。
     */
    @Transactional(rollbackFor = Exception.class)
    public ProductDetailResponse publish(Long productId) {
        Product product = productRepository.findById(new ProductId(productId))
                .orElseThrow(() -> new BizException(ProductErrorCode.PRODUCT_NOT_FOUND));

        // 幂等：已是上架状态，直接返回
        if (ProductStatus.ON_SHELF == product.getStatus()) {
            log.info("publish skipped, product already on shelf, product={}", productId);
            return ProductAssembler.INSTANCE.toDetailResponse(product);
        }

        // 已删除商品不允许上架：领域层会抛 InvalidStatusTransitionException,
        // 但在这里提前拦截，返回更精确的错误码
        if (ProductStatus.DELETED == product.getStatus()) {
            throw new BizException(ProductErrorCode.PRODUCT_ALREADY_DELETED);
        }

        // 领域层状态机： DRAFT/OFF_SHELF -> ON_SHELF，同步 SKU 状态
        product.publish();

        productRepository.update(product);
        cacheRepository.evict(productId);
        eventPublisher.publishProductPublished(productId);

        log.info("product published, productId={}", productId);
        return ProductAssembler.INSTANCE.toDetailResponse(product);
    }


    /**
     * 下架商品。
     * 已下架商品，直接返回成功。
     * 草稿商品从未上架，不允许下架，返回状态非法错误。
     */
    @Transactional(rollbackFor = Exception.class)
    public ProductDetailResponse offShelf(Long productId) {
        Product product = productRepository.findById(new ProductId(productId))
                .orElseThrow(() -> new BizException(ProductErrorCode.PRODUCT_NOT_FOUND));

        // 幂等：已是下架状态，直接返回
        if (ProductStatus.OFF_SHELF == product.getStatus()) {
            log.info("offSelf skipped, product already off shelf, productId={}", productId);
            return ProductAssembler.INSTANCE.toDetailResponse(product);
        }

        // 已删除商品不允许下架
        if (ProductStatus.DELETED == product.getStatus()) {
            throw new BizException(ProductErrorCode.PRODUCT_ALREADY_DELETED);
        }

        // 草稿商品从不上架， 下架无意义
        if (ProductStatus.DRAFT == product.getStatus()) {
            throw new BizException(ProductErrorCode.PRODUCT_NOT_ON_SHELF);
        }

        // 领域层状态机：ON_SHELF -> OFF_SHELF，同步 SKU 状态
        product.offShelf();

        productRepository.update(product);
        cacheRepository.evict(productId);
        eventPublisher.publishProductUpdated(productId);

        log.info("product off shelf, productId={}", productId);
        return ProductAssembler.INSTANCE.toDetailResponse(product);
    }
}
