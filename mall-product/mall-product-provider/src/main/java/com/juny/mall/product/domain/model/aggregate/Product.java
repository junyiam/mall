package com.juny.mall.product.domain.model.aggregate;


import com.juny.mall.product.domain.exception.InvalidStatusTransitionException;
import com.juny.mall.product.domain.exception.PriceMismatchException;
import com.juny.mall.product.domain.exception.ProductDomainException;
import com.juny.mall.product.domain.model.enums.ProductStatus;
import com.juny.mall.product.domain.model.valueobject.CategoryPath;
import com.juny.mall.product.domain.model.valueobject.ProductId;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 商品聚合根。
 * 守护商品状态机、SKU 一致性、类目变更规则。
 * 所有状态流转必须经过本类方法，外部不可直接修改状态。
 * Created by jun.Y on 2026/12/10
 */
public class Product {

    private ProductId id;
    private String productNo;
    private String productName;
    private String mainImage;
    /**
     * 叶子类目 ID，落库 t_product.category_id（NOT NULL）
     */
    private Long categoryId;
    private CategoryPath categoryPath;
    private String brandName;
    private ProductStatus status;
    private List<Sku> skus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Product() {
    }

    /**
     * 创建商品，初始状态 DRAFT。
     * productId 和 productNo 由调用方生成后传入，聚合根不依赖 ID 生成器。
     */
    public static Product create(String productName, Long categoryId, CategoryPath categoryPath,
                                 String brandName, List<Sku> skus, String productNo, String mainImage) {
        if (productName == null || productName.isBlank()) {
            throw new ProductDomainException("商品名称不能为空");
        }
        if (categoryId == null) {
            throw new ProductDomainException("类目ID不能为空");
        }
        if (categoryPath == null) {
            throw new ProductDomainException("类目路径不能为空");
        }
        if (skus == null || skus.isEmpty()) {
            throw new ProductDomainException("商品至少需要一个 SKU");
        }
        Product p = new Product();
        p.productNo = productNo;
        p.productName = productName;
        p.mainImage = mainImage;
        p.categoryId = categoryId;
        p.categoryPath = categoryPath;
        p.brandName = brandName;
        p.status = ProductStatus.DRAFT;
        p.skus = new ArrayList<>(skus);
        p.createdAt = LocalDateTime.now();
        p.updatedAt = p.createdAt;
        return p;
    }

    /**
     * 从持久化数据重建聚合根。
     * 不做业务校验，调用方负责保证数据完整性。
     */
    public static Product reconstitute(ProductId id, String productNo, String productName,
                                       Long categoryId, CategoryPath categoryPath,
                                       String brandName, ProductStatus status, List<Sku> skus,
                                       LocalDateTime createdAt, LocalDateTime updatedAt,
                                       String mainImage) {
        Product p = new Product();
        p.id = id;
        p.productNo = productNo;
        p.productName = productName;
        p.mainImage = mainImage;
        p.categoryId = categoryId;
        p.categoryPath = categoryPath;
        p.brandName = brandName;
        p.status = status;
        p.skus = skus == null ? new ArrayList<>() : new ArrayList<>(skus);
        p.createdAt = createdAt;
        p.updatedAt = updatedAt;
        return p;
    }

    public void assignId(ProductId id) {
        if (this.id != null) {
            throw new ProductDomainException("商品ID已分配，不可重复设置");
        }
        this.id = id;
    }

    /**
     * 重置商品编码，仅 DRAFT 状态可调用。
     * 用于 product_no 唯一索引冲突后的重试。
     */
    public void regenerateProductNo(String newProductNo) {
        if (status != ProductStatus.DRAFT) {
            throw new InvalidStatusTransitionException("仅草稿状态可重置商品编码");
        }
        if (newProductNo == null || newProductNo.isBlank()) {
            throw new ProductDomainException("商品编码不能为空");
        }
        this.productNo = newProductNo;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 更新基础信息。null 字段表示不修改。
     * 在售商品允许修改名称和品牌，但品牌名称快照会被覆盖。
     */
    public void updateBasicInfo(String productName, String brandName, String mainImage) {
        if (productName != null) {
            if (productName.isBlank()) {
                throw new ProductDomainException("商品名称不能为空");
            }
            this.productName = productName;
        }
        // null 表示不修改主图；前端清空主图时传空字符串，按显式置空处理
        if (mainImage != null) {
            this.mainImage = mainImage;
        }
        if (brandName != null) {
            this.brandName = brandName;
        }
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 变更类目。在售商品不允许修改类目，必须先下架。
     */
    public void changeCategory(CategoryPath newCategoryPath) {
        if (newCategoryPath == null) {
            throw new ProductDomainException("类目路径不能为空");
        }
        if (status == ProductStatus.ON_SHELF) {
            throw new InvalidStatusTransitionException("在售商品不允许修改类目，请先下架");
        }
        if (status == ProductStatus.DELETED) {
            throw new InvalidStatusTransitionException("已删除商品不允许修改类目");
        }
        this.categoryPath = newCategoryPath;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 全量替换 SKU 列表。仅 DRAFT / OFF_SHELF 状态可调用。
     * 在售商品改 SKU 需先下架，避免价格和规格在用户浏览期间突变。
     */
    public void updateSkus(List<Sku> newSkus) {
        if (newSkus == null || newSkus.isEmpty()) {
            throw new ProductDomainException("SKU 列表不能为空");
        }
        if (status == ProductStatus.ON_SHELF) {
            throw new InvalidStatusTransitionException("在售商品不允许直接修改 SKU，请先下架");
        }
        if (status == ProductStatus.DELETED) {
            throw new InvalidStatusTransitionException("已删除商品不允许修改 SKU");
        }
        this.skus = new ArrayList<>(newSkus);
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 上架。仅 DRAFT / OFF_SHELF 可上架，且所有 SKU 必须有有效价格。
     * 正向白名单：DELETED、ON_SHELF 及其他任何状态均被拒绝。
     */
    public void publish() {
        if (status != ProductStatus.DRAFT && status != ProductStatus.OFF_SHELF) {
            throw new InvalidStatusTransitionException(
                    "商品当前状态[" + status + "]不允许上架，仅 DRAFT/OFF_SHELF 可上架");
        }
        if (skus.stream().anyMatch(s -> s.getPrice().isZero())) {
            throw new PriceMismatchException("上架前所有 SKU 必须设置有效价格");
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
            throw new InvalidStatusTransitionException(
                    "商品当前状态[" + status + "]不允许下架，仅 ON_SHELF 可下架");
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
            throw new InvalidStatusTransitionException("在售商品不允许删除，请先下架");
        }
        if (status == ProductStatus.DELETED) {
            return;
        }
        this.status = ProductStatus.DELETED;
        this.updatedAt = LocalDateTime.now();
    }

    public ProductId getId() {
        return id;
    }

    public String getProductNo() {
        return productNo;
    }

    public String getProductName() {
        return productName;
    }

    public String getMainImage() {
        return mainImage;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public CategoryPath getCategoryPath() {
        return categoryPath;
    }

    public String getBrandName() {
        return brandName;
    }

    public ProductStatus getStatus() {
        return status;
    }

    public List<Sku> getSkus() {
        return List.copyOf(skus);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
