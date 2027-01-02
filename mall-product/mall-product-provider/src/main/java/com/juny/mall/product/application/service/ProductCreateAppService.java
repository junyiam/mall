package com.juny.mall.product.application.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.comm.id.SnowflakeIdGenerator;
import com.juny.mall.product.api.dto.comm.BrandDTO;
import com.juny.mall.product.api.dto.comm.CategoryDTO;
import com.juny.mall.product.api.dto.comm.SkuDTO;
import com.juny.mall.product.api.dto.response.ProductDetailResponse;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.application.assembler.ProductAssembler;
import com.juny.mall.product.application.command.CreateProductCommand;
import com.juny.mall.product.application.port.ProductCachePort;
import com.juny.mall.product.application.port.cache.ProductDetailCachePort;
import com.juny.mall.product.application.port.command.InventoryCommandPort;
import com.juny.mall.product.application.port.generate.ProductNoPort;
import com.juny.mall.product.application.port.query.BrandQueryPort;
import com.juny.mall.product.application.port.CategoryQueryPort;
import com.juny.mall.product.application.port.event.ProductEventPublisher;
import com.juny.mall.product.application.support.AfterCommitExecutor;
import com.juny.mall.product.domain.model.aggregate.Product;
import com.juny.mall.product.domain.model.aggregate.Sku;
import com.juny.mall.product.domain.model.aggregate.SpecTemplate;
import com.juny.mall.product.domain.model.valueobject.*;
import com.juny.mall.product.domain.repository.ProductRepository;
import com.juny.mall.product.domain.repository.SpecTemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 商品创建用例。
 * <p><b>校验链</b>：类目存在性 → 品牌存在性 → 跨聚合加载 SpecTemplate 聚合根
 * （{@link SpecTemplateRepository} 既有只读方法，§5.1）→ SPU 参数校验 →
 * 单 SKU 规格校验 → 构建 SKU → 构建聚合根（{@code Product.create} 内部
 * {@code assertSkuSpecsUnique} 校验组合唯一性）→ 落库 → afterCommit 副作用。
 * <p><b>依赖倒置</b>（§4/§5/§14）：
 * <ul>
 *   <li>聚合持久化 → {@link ProductRepository}</li>
 *   <li>跨聚合加载聚合根 → {@link SpecTemplateRepository}（只调既有 {@code findByCategoryId}）</li>
 *   <li>本地字典 → {@link CategoryQueryPort} / {@link BrandQueryPort}（`port/local`）</li>
 *   <li>下游写 → {@link InventoryCommandPort}（`port/command`）</li>
 *   <li>缓存失效 → {@link ProductDetailCachePort}（`port/cache`）</li>
 *   <li>事件发布 → {@link ProductEventPublisher}（`port/event`）</li>
 *   <li>业务编码 → {@link ProductNoPort}（`port/generate`）</li>
 *   <li>afterCommit → {@link AfterCommitExecutor}（`application/support`）</li>
 * </ul>
 * <p><b>读侧归类</b>（§5.5）：本类为写路径——不涉及读侧归类。
 * <p><b>afterCommit 副作用</b>：缓存失效 + 库存初始化 + 事件发布统一经
 * {@link AfterCommitExecutor}——事务回滚时不执行（§5.4/§10）。
 * <p>
 * Created by jun.Y on 2026/12/11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductCreateAppService {

    private final ProductRepository productRepository;
    private final SpecTemplateRepository specTemplateRepository; // 跨聚合加载
    private final CategoryQueryPort categoryQueryPort;  // 本地字典（port/local）
    private final BrandQueryPort brandQueryPort;    // 本地字典（port/local）
    private final ProductDetailCachePort detailCachePort;
//    private final ProductCachePort cachePort;   // port/cache
    private final ProductEventPublisher eventPublisher; // port/event
    private final ProductNoPort noPort; //port/generate
    private final InventoryCommandPort inventoryCommandPort; // port/command
    private final SnowflakeIdGenerator idGen;   // mall-comm 雪花
    private final AfterCommitExecutor afterCommit;  //application/support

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

        // 3. 跨聚合加载 SpecTemplate 聚合根
        SpecTemplate template = specTemplateRepository
                .findByCategoryId(CategoryId.of(cmd.categoryId()))
                .orElseThrow(() -> new BizException(ProductErrorCode.SPEC_GROUP_NOT_FOUND));

        // 4. 模板检验：SPU attrs（必填/类型/非声明参数）
        Map<SpecParamId, String> attrs = toSpecParamIdMap(cmd.attrs());
        template.validateAttrs(attrs);

        // 5. 模板校验：每个 SKU 的 specValues（齐全/合法/非规格参数）
        // 组合唯一性由 Product.create 内部 assertSkuSpecsUnique 校验
        for (SkuDTO s : cmd.skus()) {
            template.validateSkuSpecs(toSpecParamIdMap(s.specValues()));
        }

        // 6. 生成商品编码， 用于 SKU 编码前缀
        String productNo = noPort.nextProductNo();

        // 7. 构建 SKU 实体，每个 SKU 分配独立的雪花 ID，skuCode = {productNo}-{skuId 后6位}
        List<Sku> skus = buildSkus(cmd.skus(), productNo);

        // 8. 构建聚合根，初始状态 DRAFT, product_no 本地生成
        Product product = Product.create(
                cmd.productName(),
                cmd.categoryId(),
                CategoryPath.of(category.categoryPath()),
                brandName,
                cmd.mainImage(),
                attrs,
                skus,
                productNo);
        product.assignId(new ProductId(idGen.nextId()));

        // 9. 落库：product_no 唯一索引冲突时重新生成编码并重试一次
        Product persistedProduct = persistWithRetry(product, cmd.skus(), attrs);

        // 10.afterCommit：库存初始化 + 缓存失效 + 事件发布
        afterCommit.execute(() -> {
            detailCachePort.evict(persistedProduct.getId().value());
            initInventory(persistedProduct, cmd.skus());
            eventPublisher.publishProductCreated(product.getId().value());
        });

        // 11. 返回契约响应
        return ProductAssembler.INSTANCE.toDetailResponse(product);
    }

    // ==================== 私有辅助 ====================

    /**
     * DTO 层 {@code Map<Long, String>} → 领域 {@code Map<SpecParamId, String>}。
     * <p>null/空归一为空 map——与 {@code SpecTemplate.validateAttrs}/{@code validateSkuSpecs}
     * 对空 map 的处理一致。
     */
    private Map<SpecParamId, String> toSpecParamIdMap(Map<Long, String> raw) {
        if (raw == null || raw.isEmpty()) {
            return Map.of();
        }
        Map<SpecParamId, String> result = new LinkedHashMap<>(raw.size());
        for (Map.Entry<Long, String> e : raw.entrySet()) {
            result.put(SpecParamId.of(e.getKey()), e.getValue());
        }
        return result;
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
            Map<SpecParamId, String> specValues = toSpecParamIdMap(s.specValues());

            skus.add(Sku.create(
                    s.skuName(),
                    Money.of(s.price()),
                    marketPrice,
                    s.skuImage(),
                    s.attributes(),
                    specValues,
                    skuId,
                    skuCode));
        }
        return skus;
    }

    /**
     * 持久化商品，product_no 冲突时重试一次。
     * <p>重试时 SKU 全量重建（新 skuId、新 skuCode，前缀随新 productNo）——
     * 与 {@code Product.regenerateProductNo} 保持一致。
     */
    private Product persistWithRetry(Product product, List<SkuDTO> skuDTOs,
                                     Map<SpecParamId, String> attrs) {
        try {
            productRepository.save(product);
            return product;
        } catch (DuplicateKeyException e) {
            log.warn("product_no conflict, regenerate and retry once. productNo={}",
                    product.getProductNo());
            String newProductNo = noPort.nextProductNo();
            product.regenerateProductNo(newProductNo);

            // 重新生成 Sku 编码以匹配新的 productNo
            List<Sku> regenerated = buildSkus(skuDTOs, newProductNo);
            Product retryProduct = Product.reconstitute(
                    product.getId(),
                    newProductNo,
                    product.getProductName(),
                    product.getCategoryId(),
                    product.getCategoryPath(),
                    product.getBrandName(),
                    product.getMainImage(),
                    attrs,
                    product.getStatus(),
                    regenerated,
                    0,
                    product.getCreatedAt(), product.getUpdatedAt());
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
     * 初始化库存。按 SKU 列表顺序与 SkuDTO 列表配对，取 SkuDTO.stock 作为初始库存。
     * 单个 SKU 初始化失败不影响其他 SKU，也不回滚商品创建；当前仅记录日志。
     */
    private void initInventory(Product product, List<SkuDTO> skusDTOs) {
        List<Sku> skus = product.getSkus();
        for (int i = 0; i < skus.size(); i++) {
            Sku sku = skus.get(i);
            int initialStock = (i < skusDTOs.size() && skusDTOs.get(i).stock() != null) ? skusDTOs.get(i).stock() : 0;
            try {
                inventoryCommandPort.initializeStock(sku.getId(), initialStock, 0L);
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
