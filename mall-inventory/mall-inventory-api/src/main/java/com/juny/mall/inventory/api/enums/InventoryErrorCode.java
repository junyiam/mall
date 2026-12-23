package com.juny.mall.inventory.api.enums;


import com.juny.mall.comm.api.ErrorCode;

/**
 * 库存中心错误码（BB=07）。
 * Created by jun.Y on 2026/12/18
 */
public enum InventoryErrorCode implements ErrorCode {

    // 客户端错误（1xxxxx）
    INVENTORY_PARAM_INVALID("107001", 400, "库存参数不合法", LogLevel.WARN, false),
    INVENTORY_QUANTITY_INVALID("107002", 400, "库存数量必须大于0", LogLevel.WARN, false),

    // 业务错误（2xxxxx）
    INVENTORY_NOT_FOUND("207001", 404, "库存记录不存在", LogLevel.WARN, false),
    INVENTORY_INSUFFICIENT("207002", 409, "库存不足", LogLevel.WARN, false),
    INVENTORY_LOCK_INSUFFICIENT("207003", 409, "锁定库存不足", LogLevel.WARN, false),
    INVENTORY_ALREADY_INITIALIZED("207004", 409, "库存已初始化", LogLevel.WARN, false),
    INVENTORY_OPERATION_CONFLICT("207005", 409, "库存操作冲突，请重试", LogLevel.WARN, false),
    INVENTORY_ADJUST_DISABLED("207006", 403, "当前不允许手动调整库存", LogLevel.WARN, false),
    INVENTORY_ADJUST_OUT_OF_RANGE("207007", 409, "调整后库存超出允许范围", LogLevel.WARN, false),

    // 系统错误（3xxxxx）
    INVENTORY_DB_ERROR("307001", 500, "库存数据操作失败", LogLevel.ERROR, true),
    INVENTORY_CONCURRENT_CONFLICT("307002", 500, "库存并发更新冲突，请重试", LogLevel.ERROR, true),
    INVENTORY_EVENT_PUBLISH_FAILED("307003", 500, "库存事件发布失败", LogLevel.ERROR, true);

    private final String code;
    private final int httpStatus;
    private final String message;
    private final LogLevel logLevel;
    private final boolean retryable;

    InventoryErrorCode(String code, int httpStatus, String message,
                       LogLevel logLevel, boolean retryable) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
        this.logLevel = logLevel;
        this.retryable = retryable;
    }

    @Override
    public String getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }

    @Override
    public int getHttpStatus() {
        return httpStatus;
    }

    @Override
    public LogLevel getLogLevel() {
        return logLevel;
    }

    @Override
    public boolean isRetryable() {
        return retryable;
    }
}