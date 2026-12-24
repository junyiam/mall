package com.juny.mall.order.provider.exception;


import com.juny.mall.comm.api.ErrorCode;

/**
 * 订单中心错误码（BB=03）。
 *  Created by jun.Y on 2026/12/22
 */
public enum OrderErrorCode implements ErrorCode {

    // ===== 客户端错误（1xxxxx） =====
    ORDER_PARAM_INVALID          ("103001", 400, "订单参数不合法",            LogLevel.WARN,  false),
    IDEMPOTENCY_KEY_REQUIRED     ("103002", 400, "幂等键不能为空",            LogLevel.WARN,  false),

    // ===== 业务错误（2xxxxx） =====
    ORDER_NOT_FOUND              ("203001", 404, "订单不存在",               LogLevel.WARN,  false),
    ORDER_STATUS_INVALID         ("203002", 409, "订单状态不允许当前操作",    LogLevel.WARN,  false),
    ORDER_ALREADY_PAID           ("203003", 409, "订单已支付不可重复支付",    LogLevel.WARN,  false),
    ADDRESS_INVALID              ("203004", 400, "收货地址无效",             LogLevel.WARN,  false),
    ORDER_ALREADY_CANCELLED      ("203005", 409, "订单已取消",               LogLevel.WARN,  false),
    ORDER_TIMEOUT_CLOSED         ("203006", 409, "订单已超时关闭",           LogLevel.WARN,  false),

    // ===== 系统错误（3xxxxx） =====
    ORDER_DB_ERROR               ("303001", 500, "订单数据操作失败",          LogLevel.ERROR, true),
    ORDER_NO_GENERATE_FAILED     ("303002", 500, "订单号生成失败",            LogLevel.ERROR, true),

    // ===== 下游依赖（4xxxxx） =====
    // ===== 下游依赖：库存服务（4030xx） =====
    INVENTORY_LOCK_FAILED        ("403001", 409, "库存锁定失败",              LogLevel.WARN,  false),
    INVENTORY_SERVICE_TIMEOUT    ("403002", 504, "库存服务响应超时",           LogLevel.ERROR, true),
    INVENTORY_SERVICE_UNAVAILABLE("403003", 503, "库存服务暂时不可用",         LogLevel.ERROR, true),

    // ===== 下游依赖：商品服务（4031xx） =====
    PRODUCT_SERVICE_TIMEOUT      ("403101", 504, "商品服务响应超时",           LogLevel.ERROR, true),
    PRODUCT_SERVICE_UNAVAILABLE  ("403102", 503, "商品服务暂时不可用",         LogLevel.ERROR, true),
    SKU_NOT_FOUND                ("403103", 404, "所选规格不存在或已失效",     LogLevel.WARN,  false),

    // ===== 下游依赖：用户服务（4032xx） =====
    USER_SERVICE_TIMEOUT         ("403201", 504, "用户服务响应超时",           LogLevel.ERROR, true),
    USER_SERVICE_UNAVAILABLE     ("403202", 503, "用户服务暂时不可用",         LogLevel.ERROR, true),

    // ===== 下游依赖：支付服务（4036xx） =====
    PAYMENT_CREATE_FAILED        ("403601", 502, "创建支付单失败",             LogLevel.ERROR, true),
    PAYMENT_SERVICE_TIMEOUT      ("403602", 504, "支付服务响应超时",           LogLevel.ERROR, true),
    PAYMENT_SERVICE_UNAVAILABLE  ("403603", 503, "支付服务暂时不可用",         LogLevel.ERROR, true);

    private final String code;
    private final int httpStatus;
    private final String message;
    private final LogLevel logLevel;
    private final boolean retryable;

    OrderErrorCode(String code, int httpStatus, String message,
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