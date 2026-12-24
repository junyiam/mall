package com.juny.mall.product.application.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.product.api.dto.response.ProductDetailResponse;
import com.juny.mall.product.api.dto.response.ProductPageResponse;
import com.juny.mall.product.api.dto.response.SkuDetailResponse;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.application.assembler.ProductAssembler;
import com.juny.mall.product.application.command.ListProductCommand;
import com.juny.mall.product.domain.model.aggregate.Product;
import com.juny.mall.product.domain.model.valueobject.ProductId;
import com.juny.mall.product.domain.repository.ProductRepository;
import com.juny.mall.product.infrastructure.cache.ProductCacheRepository;
import com.juny.mall.product.infrastructure.persistence.converter.ProductPoConverter;
import com.juny.mall.product.infrastructure.persistence.mapper.ProductQueryMapper;
import com.juny.mall.product.infrastructure.persistence.mapper.SkuMapper;
import com.juny.mall.product.infrastructure.persistence.po.SkuPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@Service
@RequiredArgsConstructor
public class ProductQueryAppService {

    private final ProductRepository productRepository;
    private final ProductCacheRepository cacheRepository;
    private final ProductQueryMapper queryMapper;
    private final SkuMapper skuMapper;
    private final ProductPoConverter converter;

    public ProductDetailResponse getProduct(Long productId) {
        // 1. 先查缓存（Caffeine + Redis 两级缓存， 由 ProductCacheRepository 内部决定）
        return cacheRepository.get(productId).orElseGet(() -> {
            // 2. 缓存未命中，查 DB
            Product product = productRepository.findById(new ProductId(productId))
                    .orElseThrow(() -> new BizException(ProductErrorCode.PRODUCT_NOT_FOUND));
            ProductDetailResponse resp = ProductAssembler.INSTANCE.toDetailResponse(product);
            // 3. 回填缓存（已删除商品不缓存）
            cacheRepository.put(productId, resp);
            return resp;
        });
    }

    public SkuDetailResponse getSku(Long skuId) {
        SkuPO po = skuMapper.selectSnapshotById(skuId);
        if (po == null) {
            return null;
        }
        return new SkuDetailResponse(
                po.getId(),
                po.getSkuName(),
                po.getPrice(),
                po.getMarketPrice(),
                po.getSkuImage(),
                converter.parseAttributes(po.getAttributes()),
                po.getStatus());
    }

    public ProductPageResponse listProducts(ListProductCommand cmd) {
        // 分页查询走读模型，不经过领域层，不查缓存
        return queryMapper.selectPage(cmd);
    }
}
