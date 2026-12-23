package com.juny.mall.bff.admin.dto.response;


import java.util.List;

/**
 * 批量修改结果。
 * 每个 SKU 独立结果，区分价格/库存/预警值三个字段的成功失败。
 * Created by jun.Y on 2026/12/21
 */
public record AdminBatchUpdateSkuVO(
        int total,
        int fullySuccessCount,
        int partialFailCount,
        List<SkuUpdateResult> results
) {
    public record SkuUpdateResult(
            Long skuId,
            boolean allSuccess,
            FieldResult price,
            FieldResult stock,
            FieldResult threshold
    ) {}

    public record FieldResult(
            boolean success,
            boolean modified,
            String errorCode,
            String message
    ) {
        public static FieldResult notModified() {
            return new FieldResult(true, false, null, null);
        }

        public static FieldResult updated() {
            return new FieldResult(true, true, null, null);
        }

        public static FieldResult fail(String errorCode, String message) {
            return new FieldResult(false, true, errorCode, message);
        }
    }
}