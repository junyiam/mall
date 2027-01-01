package com.juny.mall.product.api.enums;


import com.juny.mall.comm.api.ErrorCode;

/**
 * 商品中心错误码（BB=02）。
 * 编码规则：A-BB-CCC，A 为来源层级，BB=02 为商品领域，CCC 为场景序号。
 * 1xxxxx 由 BFF 使用，2xxxxx/3xxxxx/4xxxxx 由 product-provider 使用。
 * Created by jun.Y on 2026/12/11
 */
public enum ProductErrorCode implements ErrorCode {

    // ===== 客户端错误（BFF 参数校验，1xxxxx） =====
    PRODUCT_PARAM_INVALID("102001", 400, "商品参数不合法", LogLevel.WARN, false),
    PRODUCT_ID_REQUIRED("102002", 400, "商品ID不能为空", LogLevel.WARN, false),
    PRODUCT_SKU_EMPTY("102003", 400, "商品至少需要一个SKU", LogLevel.WARN, false),
    PRODUCT_PRICE_INVALID("102004", 400, "商品价格不合法", LogLevel.WARN, false),

    // ===== 业务规则错误（2xxxxx） =====
    PRODUCT_NOT_FOUND("202001", 404, "商品不存在或已下架", LogLevel.WARN, false),
    PRODUCT_OFF_SHELF("202002", 409, "该商品已下架", LogLevel.WARN, false),
    SKU_NOT_FOUND("202006", 404, "所选规格暂不可售", LogLevel.WARN, false),
    PRODUCT_ALREADY_ON_SHELF("202008", 409, "商品已在售，不可重复上架", LogLevel.WARN, false),
    PRODUCT_ALREADY_DELETED("202009", 409, "商品已删除", LogLevel.WARN, false),
    PRODUCT_STATUS_INVALID("202010", 409, "商品状态流转非法", LogLevel.WARN, false),
    CATEGORY_NOT_FOUND("202011", 404, "所选商品类目不存在", LogLevel.WARN, false),
    BRAND_NOT_FOUND("202012", 404, "所选商品品牌不存在", LogLevel.WARN, false),
    PRODUCT_NOT_ON_SHELF("202013", 409, "商品尚未上架，无法下架", LogLevel.WARN, false),
    SKU_ID_REQUIRED("202014", 409, "SKU信息已变更，请刷新商品详情后重试", LogLevel.WARN, false),
    PRODUCT_IMAGE_INVALID("202015", 400, "商品图片格式不合法", LogLevel.WARN, false),
    SPEC_PARAM_INVALID("202020", 400, "商品参数不合法", LogLevel.WARN, false),
    SPEC_PARAM_REQUIRED("202021", 400, "必填商品参数缺失", LogLevel.WARN, false),
    SPEC_VALUE_INVALID("202022", 400, "规格值不在可选范围内", LogLevel.WARN, false),
    SKU_SPEC_INCOMPLETE("202023", 400, "SKU规格组合不完整", LogLevel.WARN, false),
    SKU_SPEC_DUPLICATE("202024", 409, "SKU规格组合重复", LogLevel.WARN, false),
    SPEC_GROUP_NOT_FOUND("202030", 404, "规格参数组不存在", LogLevel.WARN, false),
    SPEC_GROUP_NOT_EMPTY("202031", 409, "规格参数组下存在参数，不可删除", LogLevel.WARN, false),
    SPEC_PARAM_NOT_FOUND("202032", 404, "规格参数不存在", LogLevel.WARN, false),
    SPEC_GROUP_NAME_DUPLICATE("202033", 409, "同一分类下规格组名重复", LogLevel.WARN, false),
    SPEC_PARAM_NAME_DUPLICATE("202034", 409, "同一组下参数名重复", LogLevel.WARN, false),
    SPEC_PARAM_OPTIONS_REQUIRED("202035", 400, "ENUM类型必须提供可选值", LogLevel.WARN, false),

    // ===== 系统错误（3xxxxx） =====
    PRODUCT_DB_ERROR("302001", 500, "系统繁忙，请稍后重试", LogLevel.ERROR, true),
    PRODUCT_CACHE_ERROR("302002", 500, "系统繁忙，请稍后重试", LogLevel.ERROR, true),
    PRODUCT_ID_GENERATE_FAILED("302003", 500, "系统繁忙，请稍后重试", LogLevel.ERROR, true),
    PRODUCT_IMAGE_UPLOAD_FAILED("302004", 500, "商品图片上传失败", LogLevel.ERROR, true),

    // ===== 第三方/下游错误（4xxxxx） =====
    INVENTORY_SERVICE_TIMEOUT("402001", 504, "调库存中心超时", LogLevel.ERROR, true),
    CATEGORY_SERVICE_ERROR("402002", 503, "服务暂不可用，请稍后重试", LogLevel.ERROR, true),
    INVENTORY_SERVICE_UNAVAILABLE("402003", 503, "库存服务暂时不可用", LogLevel.ERROR, true);

    private final String code;
    private final int httpStatus;
    private final String message;
    private final LogLevel logLevel;
    private final boolean retryable;

    ProductErrorCode(String code, int httpStatus, String message,
                     LogLevel logLevel, boolean retryable) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
        this.logLevel = logLevel;
        this.retryable = retryable;
    }

    @Override public String getCode() { return code; }
    @Override public String getMessage() { return message; }
    @Override public int getHttpStatus() { return httpStatus; }
    @Override public LogLevel getLogLevel() { return logLevel; }
    @Override public boolean isRetryable() { return retryable; }
}