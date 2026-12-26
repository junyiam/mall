package com.juny.mall.product.infrastructure.persistence.converter;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.juny.mall.product.domain.model.aggregate.Product;
import com.juny.mall.product.domain.model.aggregate.Sku;
import com.juny.mall.product.domain.model.enums.ProductStatus;
import com.juny.mall.product.domain.model.enums.SkuStatus;
import com.juny.mall.product.domain.model.valueobject.CategoryPath;
import com.juny.mall.product.domain.model.valueobject.Money;
import com.juny.mall.product.domain.model.valueobject.ProductId;
import com.juny.mall.product.infrastructure.persistence.po.ProductPO;
import com.juny.mall.product.infrastructure.persistence.po.SkuPO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.util.Map;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@Mapper(componentModel = "spring")
public interface ProductPoConverter {

    ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    TypeReference<Map<String, String>> ATTRIBUTES_TYPE = new TypeReference<>() {};

    @Mapping(target = "id", source = "id.value")
    @Mapping(target = "categoryPath", source = "categoryPath.value")
    @Mapping(target = "status", source = "status")
    ProductPO toPO(Product product);

    /**
     * SKU 领域对象 -> PO。
     * 手写实现：Map<String, String> attributes 需要序列化为 JSON 字符串，
     * MapStruct 无法自动处理 Map -> String 的映射。
     */
    default SkuPO toSkuPO(Sku sku) {
        if (sku == null) {
            return null;
        }
        SkuPO po = new SkuPO();
        po.setId(sku.getId());
        po.setSkuCode(sku.getSkuCode());
        po.setSkuName(sku.getSkuName());
        po.setPrice(sku.getPrice().amount());
        if (sku.getMarketPrice() != null) {
            po.setMarketPrice(sku.getMarketPrice().amount());
        }
        po.setSkuImage(sku.getSkuImage());
        po.setAttributes(serializeAttributes(sku.getAttributes()));
        po.setStatus(sku.getStatus().name());
        return po;
    }

    /**
     * PO -> 领域对象。
     * 组合主表与明细表，手写实现。
     */
    default Product toDomain(ProductPO po, List<SkuPO> skuPOs) {
        List<Sku> skus = skuPOs.stream().map(this::toSKuDomain).toList();
        return Product.reconstitute(
                new ProductId(po.getId()),
                po.getProductNo(),
                po.getProductName(),
                po.getCategoryId(),
                CategoryPath.of(po.getCategoryPath()),
                po.getBrandName(),
                ProductStatus.valueOf(po.getStatus()),
                skus,
                po.getCreatedAt(),
                po.getUpdatedAt(),
                po.getMainImage());
    }

    default Sku toSKuDomain(SkuPO po) {
        return Sku.reconstitute(
                po.getId(),
                po.getSkuCode(),
                po.getSkuName(),
                Money.of(po.getPrice()),
                po.getMarketPrice() == null ? null : Money.of(po.getMarketPrice()),
                po.getSkuImage(),
                SkuStatus.valueOf(po.getStatus()),
                parseAttributes(po.getAttributes())
        );
    }

    default String serializeAttributes(Map<String, String> attributes) {
        if (attributes == null || attributes.isEmpty()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(attributes);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "failed to serialize sku attributes", e);
        }
    }

    default Map<String, String> parseAttributes(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return OBJECT_MAPPER.readValue(json, ATTRIBUTES_TYPE);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "failed to parse sku attributes: " + json, e);
        }
    }
}
