package com.juny.mall.bff.admin.dto.response;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 雪花 ID 必须以 JSON 字符串返回，避免 JavaScript Number 精度丢失。
 * Created by jun.Y on 2026/12/17
 */
class ProductIdSerializationTest {

    private static final long PRODUCT_ID = 391852206027984896L;
    private static final long SKU_ID = 391852206023790592L;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void productAndSkuIdsSerializeAsStrings() throws Exception {
        AdminSkuVO sku = new AdminSkuVO(SKU_ID, "标准版", null, null, null, null, "DRAFT");
        AdminProductDetailVO product = new AdminProductDetailVO(
                PRODUCT_ID, "测试商品", 111L, "1/11/111", "Apple",
                "DRAFT", List.of(sku), null, null, null);

        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(product));

        assertThat(json.get("productId").isTextual()).isTrue();
        assertThat(json.get("productId").asText()).isEqualTo(String.valueOf(PRODUCT_ID));
        assertThat(json.get("skus").get(0).get("skuId").isTextual()).isTrue();
        assertThat(json.get("skus").get(0).get("skuId").asText())
                .isEqualTo(String.valueOf(SKU_ID));
        // 非雪花 ID 的普通类目字段保持原数字类型
        assertThat(json.get("categoryId").isNumber()).isTrue();
    }
}
