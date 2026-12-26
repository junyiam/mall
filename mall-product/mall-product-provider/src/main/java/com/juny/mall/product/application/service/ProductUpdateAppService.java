package com.juny.mall.product.application.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.product.api.dto.comm.BrandDTO;
import com.juny.mall.product.api.dto.comm.CategoryDTO;
import com.juny.mall.product.api.dto.comm.SkuDTO;
import com.juny.mall.product.api.dto.response.ProductDetailResponse;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.application.assembler.ProductAssembler;
import com.juny.mall.product.application.command.UpdateProductCommand;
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
import com.juny.mall.product.infrastructure.id.SnowflakeIdGenerator;
import com.juny.mall.product.infrastructure.rpc.client.InventoryApiClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 商品更新用例。
 * <p>
 * <b>部分更新语义</b>：
 * <ul>
 *   <li>{@code productName} 为 null → 不修改名称</li>
 *   <li>{@code categoryId} 为 null → 不修改类目；非 null 时校验类目存在，在售商品禁止改类目</li>
 *   <li>{@code brandId} 为 null → 不修改品牌；非 null 时校验品牌存在并更新品牌名快照</li>
 *   <li>{@code skus} 为 null → 不修改 SKU；非 null 时全量替换，在售商品禁止改 SKU</li>
 * </ul>
 * <b>语义限制</b>：null 表示"不修改"，无法表达"清除品牌关联"。如需清除品牌，
 * 应通过独立的接口或约定 special 值，当前不支持。
 * <p>
 * <b>SKU 全量替换策略</b>：
 * 请求中携带 {@code skuId} 的现有 SKU 保留原 ID、编码、状态及库存关联；
 * 未传 {@code skuId} 的条目视为新增 SKU，生成新的雪花 ID 和
 * {@code skuCode}（{productNo}-{skuId 后6位}）。请求中缺失的旧 SKU 被移除。
 * <p>
 * <b>stock 字段处理</b>：已有 SKU 的库存由库存中心管理，更新商品不修改库存；
 * 新增 SKU 使用请求中的 {@code stock} 作为初始库存，事务提交后调用库存初始化。
 * 库存变更由 {@code inventory-changed-topic} 单向回写到 {@code t_sku.stock}。
 * <p>
 * <b>事务边界</b>：事务由本方法声明，仓储的 {@code update} 加入此事务。
 * 缓存失效失败不回滚事务——记 WARN 日志，依赖 TTL 自然过期后回填正确数据。
 * 事件发布通过 {@code afterCommit} 回调，事务回滚时事件不发出。
 * <p>
 * <b>并发控制</b>：{@code Product} 领域对象携带 {@code version}（{@code findById} 时填充），
 * 仓储的 {@code update} 直接使用它做乐观锁，不再额外查库。
 * <p>
 * Created by jun.Y on 2026/12/11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductUpdateAppService {

    private final ProductRepository productRepository;
    private final CategoryQueryPort categoryQueryPort;
    private final BrandQueryPort brandQueryPort;
    private final ProductCacheRepository cacheRepository;
    private final ProductEventPublisher eventPublisher;
    private final SnowflakeIdGenerator idGen;
    private final InventoryApiClient inventoryApiClient;

    @Transactional(rollbackFor = Exception.class)
    public ProductDetailResponse updateProduct(UpdateProductCommand cmd) {
        // ① 加载聚合根，不存在抛 202001
        Product product = productRepository.findById(new ProductId(cmd.productId()))
                .orElseThrow(() -> new BizException(ProductErrorCode.PRODUCT_NOT_FOUND));

        // ② 类目变更：非 null 时校验类目存在，领域层拒绝在售商品改类目
        if (cmd.categoryId() != null) {
            CategoryDTO category = categoryQueryPort.getById(cmd.categoryId());
            if (category == null) {
                throw new BizException(ProductErrorCode.CATEGORY_NOT_FOUND);
            }
            product.changeCategory(CategoryPath.of(category.categoryPath()));
        }

        // ③ 品牌变更：非 null 时校验品牌存在，取品牌名快照
        String brandName = null;
        if (cmd.brandId() != null) {
            BrandDTO brand = brandQueryPort.getById(cmd.brandId());
            if (brand == null) {
                throw new BizException(ProductErrorCode.BRAND_NOT_FOUND);
            }
            brandName = brand.brandName();
        }

        // ④ 基础信息更新：null 字段由领域层跳过（mainImage 为 null 时保留原图）
        product.updateBasicInfo(cmd.productName(), brandName, cmd.mainImage());

        // ⑤ SKU 全量替换：已有 ID 必须保留，避免切断库存关联；未传 ID 的视为新增 SKU
        List<NewSkuStock> newSkuStocks = new ArrayList<>();
        if (cmd.skus() != null) {
            boolean anySkuIdProvided = cmd.skus().stream()
                    .anyMatch(s -> s.skuId() != null);
            if (!product.getSkus().isEmpty() && !anySkuIdProvided) {
                // 旧版调用方的全量更新不含 skuId。无法区分“编辑旧 SKU”和“全部替换”，
                // 拒绝请求比静默重建 ID、切断库存关联更安全。
                throw new BizException(ProductErrorCode.SKU_ID_REQUIRED,
                        "全量更新已有商品时至少需要回传一个 skuId");
            }

            Map<Long, Sku> existingById = product.getSkus().stream()
                    .collect(Collectors.toMap(Sku::getId, Function.identity()));
            Set<Long> processedIds = new HashSet<>();
            List<Sku> newSkus = new ArrayList<>(cmd.skus().size());
            for (SkuDTO s : cmd.skus()) {
                Sku existing = null;
                Long skuId = s.skuId();
                if (skuId != null) {
                    existing = existingById.get(skuId);
                    if (existing == null) {
                        throw new BizException(ProductErrorCode.SKU_NOT_FOUND,
                                "SKU不存在或不属于当前商品, skuId=" + skuId);
                    }
                    if (!processedIds.add(skuId)) {
                        throw new BizException(ProductErrorCode.PRODUCT_PARAM_INVALID,
                                "SKU ID重复, skuId=" + skuId);
                    }
                } else {
                    skuId = idGen.nextId();
                }

                String skuCode = existing != null
                        ? existing.getSkuCode()
                        : generateSkuCode(product.getProductNo(), skuId);
                Money marketPrice = s.marketPrice() == null
                        ? null : Money.of(s.marketPrice());
                if (existing != null) {
                    newSkus.add(Sku.reconstitute(
                            skuId, skuCode, s.skuName(), Money.of(s.price()), marketPrice,
                            s.skuImage(), existing.getStatus(), s.attributes()));
                } else {
                    newSkus.add(Sku.create(
                            s.skuName(), Money.of(s.price()), marketPrice,
                            s.skuImage(), s.attributes(), skuId, skuCode));
                    newSkuStocks.add(new NewSkuStock(skuId,
                            s.stock() == null ? 0 : s.stock()));
                }
            }
            product.updateSkus(newSkus);
        }

        // ⑥ 落库：使用领域对象携带的 version 做乐观锁
        productRepository.update(product);
        registerInventoryInitAfterCommit(product.getId().value(), newSkuStocks);

        // ⑦ 缓存失效：失败不回滚事务，依赖 TTL 自然恢复
        evictCacheSafely(product.getId().value());

        // ⑧ 事件发布：afterCommit 发送，事务回滚时事件不发出
        eventPublisher.publishProductUpdated(product.getId().value());

        log.info("product updated, productId={}, productNo={}, skuCount={}",
                product.getId().value(), product.getProductNo(),
                product.getSkus().size());

        return ProductAssembler.INSTANCE.toDetailResponse(product);
    }

    /**
     * 新增 SKU 的库存初始化在商品事务提交后执行；失败仅记录日志，不回滚商品更新。
     */
    private void registerInventoryInitAfterCommit(Long productId,
                                                   List<NewSkuStock> newSkuStocks) {
        if (newSkuStocks.isEmpty()) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            initInventory(productId, newSkuStocks);
                        }
                    });
        } else {
            initInventory(productId, newSkuStocks);
        }
    }

    private void initInventory(Long productId, List<NewSkuStock> newSkuStocks) {
        for (NewSkuStock skuStock : newSkuStocks) {
            try {
                inventoryApiClient.initializeStock(
                        skuStock.skuId(), skuStock.initialStock(), 0L);
                log.info("inventory initialized, productId={}, skuId={}, stock={}",
                        productId, skuStock.skuId(), skuStock.initialStock());
            } catch (Exception e) {
                log.error("initialize stock failed, productId={}, skuId={}, stock={}",
                        productId, skuStock.skuId(), skuStock.initialStock(), e);
                // 商品更新已提交；当前无自动重试，需人工对账补偿
            }
        }
    }

    private record NewSkuStock(Long skuId, int initialStock) {
    }

    /**
     * 缓存失效容错处理。
     * Redis 不可用时记 WARN 日志，不回滚商品更新——数据库已更新成功，
     * 缓存 TTL 过期后下次查询会回填正确数据。
     */
    private void evictCacheSafely(Long productId) {
        try {
            cacheRepository.evict(productId);
        } catch (Exception e) {
            log.warn("cache evict failed after product update, productId={}, "
                            + "will be repaired by TTL, msg={}",
                    productId, e.getMessage());
        }
    }

    /**
     * 生成 SKU 编码：{productNo}-{skuId 后 6 位}。
     * 用 skuId 后 6 位保证每次生成唯一，避免全量替换时触发 uk_sku_code 冲突。
     */
    private String generateSkuCode(String productNo, Long skuId) {
        long suffix = Math.abs(skuId % 1_000_000L);
        return productNo + "-" + String.format("%06d", suffix);
    }
}
