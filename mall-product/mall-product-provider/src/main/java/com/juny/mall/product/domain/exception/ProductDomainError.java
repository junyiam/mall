package com.juny.mall.product.domain.exception;


/**
 * 商品域领域错误标识。
 * <p><b>领域层专用</b>——只含领域规则失败语义，无协议属性（HTTP、文案、LogLevel、
 * 可重试性）。<b>零外部依赖</b>——纯枚举，不引用任何其他模块的类型（不 import api、
 * 不 import slf4j、不 import Spring）。
 * <p><b>使用方式</b>：
 * <ul>
 *   <li>领域层抛 {@code ProductDomainException.of(XXX, format, args)}</li>
 *   <li>Facade 层通过 {@code ProductErrorMapping.toApiCode} 映射为 {@code ProductErrorCode}</li>
 * </ul>
 * <b>不包含</b>：3xxxxx 系统错误、4xxxxx 下游错误——那些不是领域概念，由应用层/
 * 基础设施层通过 {@code SystemException(ProductErrorCode.XXX)} 抛出。
 *
 * Created by jun.Y on 2026/12/29
 */
public enum ProductDomainError {

    // ==================== 商品基础规则 ====================
    /** 参数不合法：名称为空、类目ID为空、SKU 列表为空、编码为空等 */
    PARAM_INVALID,
    /** 价格不合法：上架前必须所有 SKU 有有效价格（> 0） */
    PRICE_INVALID,
    /** 状态流转非法：不允许当前状态执行该操作 */
    STATUS_INVALID,
    /** 商品已在售 */
    ALREADY_ON_SHELF,
    /** 商品已删除 */
    ALREADY_DELETED,
    /** 仅草稿状态可重置商品编码 */
    ONLY_DRAFT_REGENERATE_NO,

    // ==================== 规格模板规则 ====================
    /** 规格参数不合法：不在分类模板中 / valueType 不合法 / 非规格参数 */
    SPEC_PARAM_INVALID,
    /** 必填规格参数缺失 */
    SPEC_PARAM_REQUIRED,
    /** 规格值不在 ENUM 可选范围内 / NUMBER 类型值不合法 */
    SPEC_VALUE_INVALID,
    /** SKU 规格组合不完整：缺少某个规格项 */
    SKU_SPEC_INCOMPLETE,
    /** SKU 规格组合重复：同一 SPU 下两个 SKU 规格相同 */
    SKU_SPEC_DUPLICATE,
    /** 规格组不存在（聚合内查找失败） */
    SPEC_GROUP_NOT_FOUND,
    /** 规格组下存在参数，不可删除 */
    SPEC_GROUP_NOT_EMPTY,
    /** 同一分类下规格组名重复 */
    SPEC_GROUP_NAME_DUPLICATE,
    /** 规格参数不存在（聚合内查找失败） */
    SPEC_PARAM_NOT_FOUND,
    /** 同一组下参数名重复 */
    SPEC_PARAM_NAME_DUPLICATE,
    /** ENUM 类型必须提供可选值 */
    SPEC_PARAM_OPTIONS_REQUIRED,
    /** 模板按 categoryId 加载失败（对外复用 SPEC_GROUP_NOT_FOUND） */
    SPEC_TEMPLATE_NOT_FOUND,
    /** 乐观锁冲突：并发修改（对外复用 PRODUCT_STATUS_INVALID，409） */
    SPEC_TEMPLATE_CONCURRENT_MODIFIED
}