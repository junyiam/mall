package com.juny.mall.product.domain.model.aggregate;


import com.juny.mall.product.domain.exception.ProductDomainError;
import com.juny.mall.product.domain.exception.ProductDomainException;
import com.juny.mall.product.domain.model.enums.SkuStatus;
import com.juny.mall.product.domain.model.valueobject.Money;
import com.juny.mall.product.domain.model.valueobject.SpecParamId;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * SKU 实体（Product 聚合内实体）。
 * <p><b>聚合内实体约束</b>：
 * <ul>
 *   <li>构造与变更方法（{@code assignSkuCode} / {@code markOnShelf} / {@code markOffShelf}）
 *       <b>包级私有</b>——只能经 {@link Product} 聚合根操作</li>
 *   <li>持久化重建用 {@code public static reconstitute(...)}（infrastructure 层 Converter 用）</li>
 * </ul>
 * <p><b>规格组合唯一性</b>：{@link #buildSpecStr()} 按 paramId 升序拼接
 * {@code paramId:value|...}，与 {@code t_sku_spec_value.spec_str} 一致；唯一性校验在
 * {@link Product#assertSkuSpecsUnique}（聚合内不变量）。
 * <p><b>异常约定</b>：领域规则失败统一抛
 * {@code ProductDomainException.of(error, format, args)}——错误码 + 参数化 detail；
 * <p>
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
    /**
     * 规格属性快照：{@code {"颜色":"黑","尺码":"L"}}，用于展示（冗余；specValues 是权威数据）
     */
    private Map<String, String> attributes;
    /**
     * 规格组合值：{@code SpecParamId → value}，由 SpecTemplate.validateSkuSpecs 在应用层校验
     */
    private Map<SpecParamId, String> specValues;
    /**
     * 乐观锁版本号（t_sku.version 映射；应用层 update 成功后调 incrementVersion 同步）
     */
    private int version;

    private Sku() {}

    // ==================== 工厂方法 ====================

    /**
     * 创建 SKU。初始状态 DRAFT。
     * <p>skuCode 由应用层按 {@code {productNo}-{skuId后6位}} 生成（依赖 id），
     * 故 id 与 skuCode 一并传入——不依赖 ID 生成器。
     *
     * @param marketPrice 划线价，可为 null
     * @param skuImage    SKU 图片 URL，可为 null
     * @param attributes  规格属性快照，可为 null（归一为空 map）
     * @param specValues  规格组合值 {@code SpecParamId → value}，可为 null（归一为空 map）
     * @param id          SKU ID（应用层雪花生成，用于 skuCode 计算）
     * @param skuCode     SKU 业务编码，由应用层生成
     */
    public static Sku create(String skuName, Money price, Money marketPrice,
                             String skuImage, Map<String, String> attributes,
                             Map<SpecParamId, String> specValues,
                             Long id, String skuCode) {
        if (skuName == null || skuName.isBlank()) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "skuName is blank");
        }
        if (price == null) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "price is null");
        }
        if (skuCode == null || skuCode.isBlank()) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "skuCode is blank");
        }
        if (id == null) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "skuId is null");
        }

        Sku sku = new Sku();
        sku.id = id;
        sku.skuCode = skuCode;
        sku.skuName = skuName;
        sku.price = price;
        sku.marketPrice = marketPrice;
        sku.skuImage = skuImage;
        sku.status = SkuStatus.DRAFT;
        sku.attributes = attributes == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(attributes));
        sku.specValues = specValues == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(specValues));
        sku.version = 0;
        return sku;
    }

    /**
     * 从持久化数据重建。不做业务校验，调用方（Converter）负责保证数据完整性。
     */
    public static Sku reconstitute(Long id, String skuCode, String skuName,
                                   Money price, Money marketPrice, String skuImage,
                                   SkuStatus status, Map<String, String> attributes,
                                   Map<SpecParamId, String> specValues, int version) {
        Sku sku = new Sku();
        sku.id = id;
        sku.skuCode = skuCode;
        sku.skuName = skuName;
        sku.price = price;
        sku.marketPrice = marketPrice;
        sku.skuImage = skuImage;
        sku.status = status;
        sku.attributes = attributes == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(attributes));
        sku.specValues = specValues == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(specValues));
        sku.version = version;
        return sku;
    }

    // ==================== 包级私有变更方法（仅 Product 聚合根可调） ====================

    /**
     * 重置 SKU 编码。仅用于 {@code product_no} 冲突重试场景——
     * {@link Product#regenerateProductNo} 后同步刷新 skuCode。
     * <p><b>包级私有</b>——只能经 Product 聚合根调用（CLAUDE.md §7）。
     */
    void assignSkuCode(String skuCode) {
        if (skuCode == null || skuCode.isBlank()) {
            throw new ProductDomainException(ProductDomainError.PARAM_INVALID, "skuCode is blank");
        }
        this.skuCode = skuCode;
    }

    /**
     * 由聚合根调用，商品上架时同步 SKU 状态。
     * <p>幂等：已在售则不处理；仅 DRAFT / OFF_SHELF → ON_SHELF。
     * <p><b>包级私有</b>——只能经 {@link Product#publish} 调用（CLAUDE.md §7）。
     */
    void markOnShelf() {
        if (status == SkuStatus.OFF_SHELF || status == SkuStatus.DRAFT) {
            this.status = SkuStatus.ON_SHELF;
        }
    }

    /**
     * 由聚合根调用，商品下架时同步 SKU 状态。
     * <p>幂等：非在售不处理；仅 ON_SHELF → OFF_SHELF。
     * <p><b>包级私有</b>——只能经 {@link Product#offShelf} 调用（CLAUDE.md §7）。
     */
    void markOffShelf() {
        if (status == SkuStatus.ON_SHELF) {
            this.status = SkuStatus.OFF_SHELF;
        }
    }

    // ==================== 规格组合唯一性 ====================

    /**
     * 规格值按 paramId 升序拼接：{@code paramId:value|...}，与
     * {@code t_sku_spec_value.spec_str} 一致。
     * <p>用途：
     * <ul>
     *   <li>{@link Product#assertSkuSpecsUnique} 的规格组合唯一性校验</li>
     *   <li>持久化写入 {@code t_sku_spec_value.spec_str} 列（{@code uk_spu_spec_str} 唯一索引兜底）</li>
     * </ul>
     * <p>{@code specValues} 在 create/reconstitute 时已归一为空 map，此处不会 NPE。
     */
    public String buildSpecStr() {
        return specValues.entrySet().stream()
                .sorted(Comparator.comparing(e -> e.getKey().value()))
                .map(e -> e.getKey().value() + ":" + e.getValue())
                .collect(Collectors.joining("|"));
    }

    // ==================== 版本同步 ====================

    /**
     * 乐观锁版本递增（应用层 update 成功后调用；@Version 只回填 PO，不回填领域对象）
     */
    public void incrementVersion() {
        this.version++;
    }

    // ==================== 只读访问 ====================

    public Long getId() {return id;}

    public String getSkuCode() {return skuCode;}

    public String getSkuName() {return skuName;}

    public Money getPrice() {return price;}

    public Money getMarketPrice() {return marketPrice;}

    public String getSkuImage() {return skuImage;}

    public SkuStatus getStatus() {return status;}

    /**
     * 规格属性快照（不可变视图，允许 null value——非必填属性可为 null）
     */
    public Map<String, String> getAttributes() {return attributes;}

    /**
     * 规格组合值（不可变视图，允许 null value——非必填规格值可为 null）
     */
    public Map<SpecParamId, String> getSpecValues() {return specValues;}

    public int getVersion() {return version;}
}