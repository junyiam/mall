package com.juny.mall.product.domain.model.aggregate;


import com.juny.mall.product.domain.exception.ProductDomainException;
import com.juny.mall.product.domain.model.enums.SkuStatus;
import com.juny.mall.product.domain.model.valueobject.Money;

import java.util.Map;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public class Sku {

    private Long id;
    private String skuCode;
    private String skuName;
    private Money price;
    private Money marketPrice;
    private String skuImage;
    private SkuStatus status;
    private Map<String, String> attributes;

    private Sku() {
    }

    /**
     * 创建 SKU。初始状态 DRAFT，skuCode 由应用层生成传入。
     *
     * @param marketPrice 划线价，可为 null
     * @param skuImage    SKU 图片 URL, 可为 null
     * @param skuCode     SKU 业务编码，由应用层按{productNo}-{skuId 后6位}生成
     */
    public static Sku create(String skuName, Money price, Money marketPrice,
                             String skuImage, Map<String, String> attributes,
                             Long id, String skuCode) {
        if (skuName == null || skuName.isBlank()) {
            throw new ProductDomainException("SKU 名称不能为空");
        }
        if (price == null) {
            throw new ProductDomainException("SKU 价格不能为空");
        }
        if (skuCode == null || skuCode.isBlank()) {
            throw new ProductDomainException("SKU 编码不能为空");
        }

        Sku sku = new Sku();
        sku.id = id;
        sku.skuCode = skuCode;
        sku.skuName = skuName;
        sku.price = price;
        sku.marketPrice = marketPrice;
        sku.skuImage = skuImage;
        sku.status = SkuStatus.DRAFT;
        sku.attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
        return sku;
    }

    /**
     * 从持久化数据重建，不做业务校验
     */
    public static Sku reconstitute(Long id, String skuCode, String skuName,
                                   Money price, Money marketPrice, String skuImage,
                                   SkuStatus status, Map<String, String> attributes) {
        Sku sku = new Sku();
        sku.id = id;
        sku.skuCode = skuCode;
        sku.skuName = skuName;
        sku.price = price;
        sku.marketPrice = marketPrice;
        sku.skuImage = skuImage;
        sku.status = status;
        sku.attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
        return sku;
    }

    public void assignSkuCode(String skuCode) {
        this.skuCode = skuCode;
    }

    /**
     * 由聚合根调用，商品上架时同步 SKU 状态
     */
    public void markOnShelf() {
        if (status == SkuStatus.OFF_SHELF || status == SkuStatus.DRAFT) {
            this.status = SkuStatus.ON_SHELF;
        }
    }

    /**
     * 由聚合根调用，商品下架时同步 SKU 状态
     */
    public void markOffShelf() {
        if (status == SkuStatus.ON_SHELF) {
            this.status = SkuStatus.OFF_SHELF;
        }
    }

    public Long getId() {
        return id;
    }

    public String getSkuCode() {
        return skuCode;
    }

    public String getSkuName() {
        return skuName;
    }

    public Money getPrice() {
        return price;
    }

    public Money getMarketPrice() {
        return marketPrice;
    }

    public String getSkuImage() {
        return skuImage;
    }

    public SkuStatus getStatus() {
        return status;
    }

    public Map<String, String> getAttributes() {
        return attributes;
    }
}
