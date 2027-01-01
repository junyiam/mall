package com.juny.mall.product.domain.model.aggregate;


import com.juny.mall.product.domain.exception.ProductDomainError;
import com.juny.mall.product.domain.exception.ProductDomainException;
import com.juny.mall.product.domain.model.enums.ProductStatus;
import com.juny.mall.product.domain.model.valueobject.CategoryPath;
import com.juny.mall.product.domain.model.valueobject.ProductId;
import com.juny.mall.product.domain.model.valueobject.SpecParamId;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 商品聚合根。
 * <p><b>聚合内容</b>：SPU 基础信息（名称、类目、品牌、主图、attrs）、SKU 列表。
 * <p><b>不变量</b>：
 * <ul>
 *   <li>状态机流转合法：DRAFT → ON_SHELF → OFF_SHELF，DELETED 为终态</li>
 *   <li>上架前所有 SKU 必须有有效价格（> 0）</li>
 *   <li>在售商品禁止改类目、改 SKU、删除；允许改名称、品牌、主图、attrs</li>
 *   <li>已删除商品禁止任何修改</li>
 *   <li>同一 SPU 下 SKU 规格组合唯一（{@code buildSpecStr}）</li>
 * </ul>
 * <p><b>跨聚合</b>：{@code categoryId} 引用 {@code SpecTemplate} 聚合根 ID；
 * 模板校验（{@code validateAttrs}/{@code validateSkuSpecs}）在应用层通过
 * {@code SpecTemplateRepository.findByCategoryId} 加载聚合根完成——聚合根自身不做模板校验。
 * <p><b>异常约定</b>：领域规则失败统一抛
 * {@code ProductDomainException.of(error, format, args)}（错误码 + 参数化 detail），
 * <p>
 * Created by jun.Y on 2026/12/10
 */
public class Product {

    private ProductId id;
    private String productNo;
    private String productName;
    /**
     * 叶子类目 ID，落库 t_product.category_id（NOT NULL）
     */
    private Long categoryId;
    private CategoryPath categoryPath;
    private String brandName;
    private String mainImage;
    /**
     * SPU 商品参数值：{@code SpecParamId → value}，由 SpecTemplate.validateAttrs 在应用层校验
     */
    private Map<SpecParamId, String> attrs;
    private ProductStatus status;
    private List<Sku> skus;
    /**
     * 乐观锁版本号（应用层 update 成功后调 incrementVersion 同步；@Version 只回填 PO）
     */
    private int version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Product() {
    }

    // ==================== 工厂方法 ====================


    /**
     * 创建商品，初始状态 DRAFT。
     * <p>productId 与 productNo 由调用方（应用层）生成——聚合根不依赖 ID 生成器；
     * productId 通过 {@link #assignId} 分配（仓储 ASSIGN_ID 回写或应用层雪花）。
     * <p>SKU 规格组合唯一性在聚合内校验（{@link #assertSkuSpecsUnique}）。
     * <p>attrs 值合法性由 {@code SpecTemplate.validateAttrs} 在应用层校验，聚合根不做。
     */
    public static Product create(String productName, Long categoryId,
                                 CategoryPath categoryPath, String brandName,
                                 String mainImage, Map<SpecParamId, String> attrs,
                                 List<Sku> skus, String productNo) {

        if (productName == null || productName.isBlank()) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "productName is blank");
        }
        if (categoryId == null) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "categoryId is null");
        }
        if (categoryPath == null) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "categoryPath is null");
        }
        if (skus == null || skus.isEmpty()) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "sku is empty");
        }
        if (productNo == null || productNo.isBlank()) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "productNo is blank");
        }
        assertSkuSpecsUnique(skus);

        Product p = new Product();
        p.productNo = productNo;
        p.productName = productName;
        p.categoryId = categoryId;
        p.categoryPath = categoryPath;
        p.brandName = brandName;
        p.mainImage = mainImage;
        p.attrs = attrs == null ? new LinkedHashMap<>() : new LinkedHashMap<>(attrs);
        p.status = ProductStatus.DRAFT;
        p.skus = new ArrayList<>(skus);
        p.version = 0;
        p.createdAt = LocalDateTime.now();
        p.updatedAt = p.createdAt;
        return p;
    }

    /**
     * 从持久化数据重建聚合根。
     * 不做业务校验，调用方（Converter）负责保证数据完整性。
     */
    public static Product reconstitute(ProductId id, String productNo, String productName,
                                       Long categoryId, CategoryPath categoryPath,
                                       String brandName, String mainImage,
                                       Map<SpecParamId, String> attrs,
                                       ProductStatus status, List<Sku> skus,
                                       int version,
                                       LocalDateTime createdAt, LocalDateTime updatedAt) {
        Product p = new Product();
        p.id = id;
        p.productNo = productNo;
        p.productName = productName;
        p.categoryId = categoryId;
        p.categoryPath = categoryPath;
        p.brandName = brandName;
        p.mainImage = mainImage;
        p.attrs = attrs == null ? new LinkedHashMap<>() : new LinkedHashMap<>(attrs);
        p.status = status;
        p.skus = skus == null ? new ArrayList<>() : new ArrayList<>(skus);
        p.version = version;
        p.createdAt = createdAt;
        p.updatedAt = updatedAt;
        return p;
    }

    // ==================== ID 与编码 ====================

    /**
     * 分配商品 ID（仅一次）。
     * <p>仓储 save 时由 MyBatis-Plus {@code ASSIGN_ID} 回写（{@code product.assignId(po.getId())}），
     * 或应用层雪花生成器生成后传入。
     */
    public void assignId(ProductId id) {
        if (id == null) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "productId is null");
        }
        if (this.id != null) {
            throw new ProductDomainException(
                    ProductDomainError.PARAM_INVALID, "productId already assigned");
        }
        this.id = id;
    }

    /**
     * 重置商品编码，仅 DRAFT 状态可调用。
     * <p>
     * 用于 {@code product_no} 唯一索引冲突后的重试。
     */
    public void regenerateProductNo(String newProductNo) {
        if (status != ProductStatus.DRAFT) {
            throw ProductDomainException.of(
                    ProductDomainError.ONLY_DRAFT_REGENERATE_NO,
                    "productId=%s, status=%s", idValue(), status);
        }
        if (newProductNo == null || newProductNo.isBlank()) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "productNo is blank");
        }
        this.productNo = newProductNo;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 更新基础信息。null 字段表示不修改。
     * <p>在售商品允许修改名称、品牌、主图；已删除商品禁止修改。
     */
    public void updateBasicInfo(String productName, String brandName, String mainImage) {
        if (status == ProductStatus.DELETED) {
            throw new ProductDomainException(ProductDomainError.ALREADY_DELETED);
        }
        if (productName != null) {
            if (productName.isBlank()) {
                throw new ProductDomainException(
                        ProductDomainError.PARAM_INVALID, "productName is blank");
            }
            this.productName = productName;
        }
        if (brandName != null) {
            this.brandName = brandName;
        }
        // null 表示不修改主图；前端清空主图时传空字符串，按显式置空处理
        if (mainImage != null) {
            this.mainImage = mainImage;
        }
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 更新 SPU 商品参数（attrs）。 null 表示不修改；空 map 表示 清空侠参数。
     * <p>已删除商品禁止修改；在售商品允许修改 attrs。
     * <p>值合法性由 {@code SpecTemplate.validateAttrs} 在应用层校对，聚合根不做。
     */
    public void updateAttrs(Map<SpecParamId, String> newAttrs) {
        if (status == ProductStatus.DELETED) {
            throw new ProductDomainException(ProductDomainError.ALREADY_DELETED);
        }
        if (newAttrs == null) {
            return;
        }
        this.attrs = new LinkedHashMap<>(attrs);
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 变更类目。在售商品不允许修改类目（必须先下架）；已删除商品禁止修改。
     * <p>新类目下 attrs / skus 的兼容性由应用层调 {@code SpecTemplate.validateAttrs} /
     * {@code validateSkuSpecs} 校验。
     */
    public void changeCategory(Long newCategoryId, CategoryPath newCategoryPath) {
        if (newCategoryId == null) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "category is null");
        }
        if (newCategoryPath == null) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "categoryPath is null");
        }
        if (status == ProductStatus.ON_SHELF) {
            throw ProductDomainException.of(
                    ProductDomainError.STATUS_INVALID,
                    "categoryChange rejected, productId=%s, status=%s", idValue(), status);
        }
        if (status == ProductStatus.DELETED) {
            throw new ProductDomainException(ProductDomainError.ALREADY_DELETED);
        }
        this.categoryId = newCategoryId;
        this.categoryPath = newCategoryPath;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 全量替换 SKU 列表。仅 DRAFT / OFF_SHELF 状态可调用;
     * 在售商品改 SKU 需先下架（避免价格和规格在用户浏览期间突变）。
     * <p>SKU 规格组合唯一性在聚合内校验（{@link #assertSkuSpecsUnique}）
     */
    public void updateSkus(List<Sku> newSkus) {
        if (newSkus == null || newSkus.isEmpty()) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "sku is empty");
        }
        if (status == ProductStatus.ON_SHELF) {
            throw ProductDomainException.of(ProductDomainError.STATUS_INVALID,
                    "skuUpdate rejected, productId=%s, status=%s", idValue(), status);
        }
        if (status == ProductStatus.DELETED) {
            throw new ProductDomainException(ProductDomainError.ALREADY_DELETED);
        }
        assertSkuSpecsUnique(skus);
        this.skus = new ArrayList<>(newSkus);
        this.updatedAt = LocalDateTime.now();
    }

    // ==================== 状态机 ====================

    /**
     * 上架。仅 DRAFT / OFF_SHELF 可上架，且所有 SKU 必须有有效价格（> 0）。
     * 正向白名单：DELETED、ON_SHELF 及其他任何状态均被拒绝。
     */
    public void publish() {
        if (status != ProductStatus.DRAFT && status != ProductStatus.OFF_SHELF) {
            throw ProductDomainException.of(
                    ProductDomainError.PARAM_INVALID,
                    "publish rejected, productId=%s, status=%s", idValue(), status);
        }
        if (skus.stream().anyMatch(s -> s.getPrice().isZero())) {
            throw ProductDomainException.of(
                    ProductDomainError.PRICE_INVALID,
                    "zero price, productId=%s", idValue());
        }
        this.status = ProductStatus.ON_SHELF;
        this.skus.forEach(Sku::markOnShelf);
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 下架。仅 ON_SHELF 可下架。
     */
    public void offShelf() {
        if (status != ProductStatus.ON_SHELF) {
            throw ProductDomainException.of(
                    ProductDomainError.STATUS_INVALID,
                    "offShelf rejected, productId=%s, status=%s", idValue(), status);
        }
        this.status = ProductStatus.OFF_SHELF;
        this.skus.forEach(Sku::markOffShelf);
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 逻辑删除。在售商品拒绝删除，必须先下架。
     * 已删除商品重复删除视为幂等成功，不抛异常。
     */
    public void markDeleted() {
        if (status == ProductStatus.ON_SHELF) {
            throw ProductDomainException.of(
                    ProductDomainError.STATUS_INVALID,
                    "offShelf rejected, productId=%s, status=%s", idValue(), status);
        }
        if (status == ProductStatus.DELETED) {
            return;
        }
        this.status = ProductStatus.DELETED;
        this.updatedAt = LocalDateTime.now();
    }

    // ==================== 版本同步 ====================

    /** 乐观锁版本递增（应用层 update 成功后调用；@Version 只回填 PO，不回填领域对象） */
    public void incrementVersion() {
        this.version++;
    }

    // ==================== 聚合内不变量 ====================

    /**
     * 校验同一 SPU 下 SKU 规格组合唯一。
     * <p>依赖 {@code Sku#buildSpecStr()}（按 paramId 升序拼接 {@code paramId:value|...}）。
     * <p>{@code create} / {@code updateSkus} 内部调用；应用层不需要重复校验。
     */
    private static void assertSkuSpecsUnique(List<Sku> skus) {
        Set<String> seen = new HashSet<>();
        for (Sku sku : skus) {
            String specStr = sku.buildSpecStr();
            if (!seen.add(specStr)) {
                throw ProductDomainException.of(
                        ProductDomainError.SKU_SPEC_DUPLICATE,
                        "duplicate specStr=%s", specStr);
            }
        }
    }

    // ==================== 只读访问 ====================

    public ProductId getId() { return id; }

    public String getProductNo() { return productNo; }

    public String getProductName() { return productName; }

    public Long getCategoryId() { return categoryId; }

    public CategoryPath getCategoryPath() { return categoryPath; }

    public String getBrandName() { return brandName; }

    public String getMainImage() { return mainImage; }

    /**
     * 返回不可变视图（允许 null value——非必填参数可为 null，与
     * {@code SpecTemplate.validateAttrs} 的 {@code v == null} 判断一致）。
     * <p>用 {@code Collections.unmodifiableMap(new LinkedHashMap<>(attrs))} 而非
     * {@code Map.copyOf}——后者对 null value 抛 NPE。
     */
    public Map<SpecParamId, String> getAttrs() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(attrs));
    }

    public ProductStatus getStatus() { return status; }

    public List<Sku> getSkus() { return List.copyOf(skus); }

    public int getVersion() { return version; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }

    // ==================== 内部辅助 ====================

    private Long idValue() {
        return id == null ? null : id.value();
    }
}
