package com.juny.mall.product.application.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.product.api.dto.comm.BrandDTO;
import com.juny.mall.product.api.dto.comm.CategoryDTO;
import com.juny.mall.product.api.dto.comm.SkuDTO;
import com.juny.mall.product.api.dto.response.ProductDetailResponse;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.application.assembler.ProductAssembler;
import com.juny.mall.product.application.command.CreateProductCommand;
import com.juny.mall.product.application.port.query.BrandQueryPort;
import com.juny.mall.product.application.port.CategoryQueryPort;
import com.juny.mall.product.application.port.ProductEventPublisher;
import com.juny.mall.product.domain.model.aggregate.Product;
import com.juny.mall.product.domain.model.aggregate.Sku;
import com.juny.mall.product.domain.model.valueobject.CategoryPath;
import com.juny.mall.product.domain.model.valueobject.Money;
import com.juny.mall.product.domain.model.valueobject.ProductId;
import com.juny.mall.product.domain.repository.ProductRepository;
import com.juny.mall.product.infrastructure.cache.ProductCacheRepository;
import com.juny.mall.product.infrastructure.id.ProductNoGenerator;
import com.juny.mall.product.infrastructure.id.SnowflakeIdGenerator;
import com.juny.mall.product.infrastructure.rpc.client.InventoryApiClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductCreateAppService {

    private final ProductRepository productRepository;
    private final CategoryQueryPort categoryQueryPort;
    private final BrandQueryPort brandQueryPort;
    private final ProductCacheRepository cacheRepository;
    private final ProductEventPublisher eventPublisher;
    private final SnowflakeIdGenerator idGen;
    private final ProductNoGenerator noGen;
    private final InventoryApiClient inventoryApiClient;

    @Transactional(rollbackFor = Exception.class)
    public ProductDetailResponse createProduct(CreateProductCommand cmd) {
        // 1. 检验校验类目是否存在（本地 Caffeine 缓存 + DB 查询，非 Dubbo 调用）
        CategoryDTO category = categoryQueryPort.getById(cmd.categoryId());
        if (category == null) {
            throw new BizException(ProductErrorCode.CATEGORY_NOT_FOUND);
        }

        // 2. 检验品牌是否存在（品牌是可选属性，brandId 为 null 时跳过）
        String brandName = null;
        if (cmd.brandId() != null) {
            BrandDTO brand = brandQueryPort.getById(cmd.brandId());
            if (brand == null) {
                throw new BizException(ProductErrorCode.BRAND_NOT_FOUND);
            }
            brandName = brand.brandName();
        }

        // 3. 生成商品编码， 用于 SKU 编码前缀
        String productNo = noGen.nextProductNo();

        // 4. 构建 SKU 实体，每个 SKU 分配独立的雪花 ID，skuCode = {productNo}-{skuId 后6位}
        List<Sku> skus = buildSkus(cmd.skus(), productNo);

        // 5. 构建聚合根，初始状态 DRAFT, product_no 本地生成
        Product product = Product.create(cmd.productName(),
                cmd.categoryId(),
                CategoryPath.of(category.categoryPath()),
                brandName,
                skus,
                productNo,
                cmd.mainImage()
        );
        product.assignId(new ProductId(idGen.nextId()));

        // 6. 落库：product_no 唯一索引冲突时重新生成编码并重试一次
        product = persistWithRetry(product, cmd.skus());

        // 7. 注册库存初始化回调（事务提交后执行）
        registerInventoryInitAfterCommit(product, cmd.skus());

        // 8. 缓存失效与事件发布（事务提交后由监听器执行）
        cacheRepository.evict(product.getId().value());
        eventPublisher.publishProductCreated(product.getId().value());

        // 9. 返回契约响应
        return ProductAssembler.INSTANCE.toDetailResponse(product);
    }

    /**
     * 构建 SKU 列表：每个 SKU 分配雪花 ID，skuCode = {productNo}-{skuId 后6位}。
     */
    private List<Sku> buildSkus(List<SkuDTO> skuDTOs, String productNo) {
        List<Sku> skus = new ArrayList<>(skuDTOs.size());
        for (SkuDTO s : skuDTOs) {
            Long skuId = idGen.nextId();
            String skuCode = generateSkuCode(productNo, skuId);
            Money marketPrice = s.marketPrice() == null
                    ? null : Money.of(s.marketPrice());
            skus.add(Sku.create(
                    s.skuName(),
                    Money.of(s.price()),
                    marketPrice,
                    s.skuImage(),
                    s.attributes(),
                    skuId,
                    skuCode
            ));
        }
        return skus;
    }

    /**
     * 持久化商品，product_no 冲突时重试一次。
     * 重试时重新生成 productNo 和所有 SKU（skuId 和 skuCode 都换新）。
     */
    private Product persistWithRetry(Product product, List<SkuDTO> skuDTOs) {
        try {
            productRepository.save(product);
            return product;
        } catch (DuplicateKeyException e) {
            log.warn("product_no conflict, regenerate and retry once. productNod={}",
                    product.getProductNo());
            String newProductNo = noGen.nextProductNo();
            product.regenerateProductNo(newProductNo);

            // 重新生成 Sku 编码以匹配新的 productNo
            List<Sku> regenerated = buildSkus(skuDTOs, newProductNo);
            Product retryProduct = Product.reconstitute(
                    product.getId(), newProductNo, product.getProductName(),
                    product.getCategoryId(), product.getCategoryPath(),
                    product.getBrandName(), product.getStatus(),
                    regenerated, product.getCreatedAt(), product.getUpdatedAt(),
                    product.getMainImage());
            try {
                productRepository.save(retryProduct);
                return retryProduct;
            } catch (DuplicateKeyException retryEx) {
                log.error("product_no conflict persists after retry. productNo={}",
                        newProductNo, retryEx);
                throw new SystemException(ProductErrorCode.PRODUCT_ID_GENERATE_FAILED, retryEx);
            }
        }
    }

    /**
     * 注册库存初始化回调。
     * 事务提交后执行，事务回滚时不执行。
     */
    private void registerInventoryInitAfterCommit(Product product, List<SkuDTO> skusDTOs) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            initInventory(product, skusDTOs);
                        }
                    }
            );
        } else {
            // 理论上 @Transactional 方法内一定在事务中，此分支为防御性兜底
            initInventory(product, skusDTOs);
        }
    }

    /**
     * 初始化库存。按 SKU 列表顺序与 SkuDTO 列表配对，取 SkuDTO.stock 作为初始库存。
     * 单个 SKU 初始化失败不影响其他 SKU，也不回滚商品创建；当前仅记录日志。
     */
    private void initInventory(Product product, List<SkuDTO> skusDTOs) {
        List<Sku> skus = product.getSkus();
        for (int i = 0; i < skus.size(); i++) {
            Sku sku = skus.get(i);
            int initialStock = (i < skusDTOs.size() && skusDTOs.get(i).stock() != null)
                    ? skusDTOs.get(i).stock() : 0;
            try {
                inventoryApiClient.initializeStock(sku.getId(), initialStock, 0L);
                log.info("inventory initialized, productId={}, skuId={}, stock={}",
                        product.getId().value(), sku.getId(), initialStock);
            } catch (Exception e) {
                log.error("initialize stock failed, productId={}, skuId={}, stock={}",
                        product.getId().value(), sku.getId(), initialStock, e);
                // 不回滚商品创建：商品已落库；当前无自动重试，需人工对账补偿
            }
        }
    }

    /**
     * 生成 SKU 编码：{productNo}-{skuId 后 6 位}。
     * 用 skuId 后 6 位保证每次生成的编码唯一，
     * 避免全量替换时重复 skuCode 触发 uk_sku_code 冲突。
     */
    private String generateSkuCode(String productNo, Long skuId) {
        long suffix = Math.abs(skuId % 1_000_000L);
        return productNo + "-" + String.format("%06d", suffix);
    }
}
