package com.juny.mall.product.application.exception;


import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.domain.exception.ProductDomainError;

/**
 * 领域错误标识 → API 错误码映射。
 * <p><b>位置</b>：application 层——依赖 domain 的 {@link ProductDomainError}
 * 和 api 的 {@link ProductErrorCode}。application 同时引用两层是允许的；
 * domain 不能 import api（零外部依赖，ArchUnit 强制）。
 * <p><b>switch 表达式无 default 分支</b>——编译期强制覆盖所有
 * {@link ProductDomainError} 枚举值。新增领域错误忘记映射编译失败。
 * <p><b>码值约束</b>：映射目标必须为 {@link ProductErrorCode} 已存在的码，
 * 不新增、不改码（CLAUDE.md §8「码值只增不改」）。缺失专用码的领域错误
 * 按语义复用现有码，在下方注释说明：
 * <ul>
 *   <li>{@code ONLY_DRAFT_REGENERATE_NO} → {@code PRODUCT_STATUS_INVALID}
 *       （状态不允许操作，409）</li>
 *   <li>{@code SPEC_TEMPLATE_NOT_FOUND} → {@code SPEC_GROUP_NOT_FOUND}
 *       （规格域 404 复用；ProductErrorCode 无 SPEC_TEMPLATE_NOT_FOUND 码）</li>
 *   <li>{@code SPEC_TEMPLATE_CONCURRENT_MODIFIED} → {@code PRODUCT_STATUS_INVALID}
 *       （409 冲突，前端提示刷新）</li>
 * </ul>
 * <p>
 * Created by jun.Y on 2026/12/29
 */
public final class ProductErrorMapping {

    private ProductErrorMapping() {
        throw new UnsupportedOperationException("utility class must not be instantiated");
    }

    /**
     * 领域错误 → API 错误码。
     * <p>{@code switch} 无 {@code default}——新增 {@link ProductDomainError}
     * 枚举值未映射时编译失败，强制覆盖。
     *
     * @param error 领域错误标识（非 null）
     * @return 对应的 API 错误码（非 null）
     */
    public static ProductErrorCode toApiCode(ProductDomainError error) {
        return switch (error) {
            // ==================== 商品基础规则 ====================
            case PARAM_INVALID -> ProductErrorCode.PRODUCT_PARAM_INVALID;
            case PRICE_INVALID -> ProductErrorCode.PRODUCT_PRICE_INVALID;
            case STATUS_INVALID -> ProductErrorCode.PRODUCT_STATUS_INVALID;
            case ALREADY_ON_SHELF -> ProductErrorCode.PRODUCT_ALREADY_ON_SHELF;
            case ALREADY_DELETED -> ProductErrorCode.PRODUCT_ALREADY_DELETED;
            // 复用状态非法码：仅草稿可重置编码 → 409 状态不允许
            case ONLY_DRAFT_REGENERATE_NO -> ProductErrorCode.PRODUCT_STATUS_INVALID;

            // ==================== 规格模板规则 ====================
            case SPEC_PARAM_INVALID -> ProductErrorCode.SPEC_PARAM_INVALID;
            case SPEC_PARAM_REQUIRED -> ProductErrorCode.SPEC_PARAM_REQUIRED;
            case SPEC_VALUE_INVALID -> ProductErrorCode.SPEC_VALUE_INVALID;
            case SKU_SPEC_INCOMPLETE -> ProductErrorCode.SKU_SPEC_INCOMPLETE;
            case SKU_SPEC_DUPLICATE -> ProductErrorCode.SKU_SPEC_DUPLICATE;
            case SPEC_GROUP_NOT_FOUND -> ProductErrorCode.SPEC_GROUP_NOT_FOUND;
            case SPEC_GROUP_NOT_EMPTY -> ProductErrorCode.SPEC_GROUP_NOT_EMPTY;
            case SPEC_GROUP_NAME_DUPLICATE -> ProductErrorCode.SPEC_GROUP_NAME_DUPLICATE;
            case SPEC_PARAM_NOT_FOUND -> ProductErrorCode.SPEC_PARAM_NOT_FOUND;
            case SPEC_PARAM_NAME_DUPLICATE -> ProductErrorCode.SPEC_PARAM_NAME_DUPLICATE;
            case SPEC_PARAM_OPTIONS_REQUIRED -> ProductErrorCode.SPEC_PARAM_OPTIONS_REQUIRED;
            // 复用规格域 404：ProductErrorCode 无 SPEC_TEMPLATE_NOT_FOUND 专用码
            case SPEC_TEMPLATE_NOT_FOUND -> ProductErrorCode.SPEC_GROUP_NOT_FOUND;
            // 复用状态非法码：乐观锁冲突 → 409 冲突，前端提示刷新
            case SPEC_TEMPLATE_CONCURRENT_MODIFIED -> ProductErrorCode.PRODUCT_STATUS_INVALID;
        };
    }
}