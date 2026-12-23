package com.juny.mall.comm.api;


/**
 * 通用错误码（BB=00）。
 * 编码规则：A-BB-CCC，A 为来源层级，BB=00 为通用领域，CCC 为场景序号。
 * 1xxxxx 客户端错误，3xxxxx 系统错误。业务领域错误码由各服务自行定义。
 * 码值一旦发布永久固定，只能追加不能修改。
 * Created by jun.Y on 2026/12/10
 */
public enum CommonErrorCode implements ErrorCode {

    // ===== 客户端错误（1xxxxx） =====
    PARAM_INVALID               ("100400", 400, "请求参数不合法",            LogLevel.WARN,  false),
    UNAUTHORIZED                ("100401", 401, "未登录或登录已过期",        LogLevel.WARN,  false),
    FORBIDDEN                   ("100403", 403, "无操作权限",               LogLevel.WARN,  false),
    NOT_FOUND                   ("100404", 404, "请求的资源不存在",          LogLevel.WARN,  false),
    METHOD_NOT_ALLOWED          ("100405", 405, "请求方法不支持",            LogLevel.WARN,  false),
    RATE_LIMITED                ("100429", 429, "请求过于频繁，请稍后重试",   LogLevel.WARN,  false),

    // ===== 系统错误（3xxxxx） =====
    SYSTEM_ERROR                ("300500", 500, "系统繁忙，请稍后重试",       LogLevel.ERROR, true),
    SERVICE_UNAVAILABLE         ("300503", 503, "服务暂时不可用，请稍后重试",  LogLevel.ERROR, true),
    RPC_TIMEOUT                 ("300504", 504, "下游服务响应超时",           LogLevel.ERROR, true),
    SERIALIZATION_FAILED        ("300501", 500, "数据序列化失败",            LogLevel.ERROR, false),
    DB_ERROR                    ("300502", 500, "数据操作失败",              LogLevel.ERROR, true),
    CACHE_ERROR                 ("300505", 500, "缓存操作失败",              LogLevel.ERROR, true),
    MQ_ERROR                    ("300506", 500, "消息发送失败",              LogLevel.ERROR, true);

    private final String code;
    private final int httpStatus;
    private final String message;
    private final LogLevel logLevel;
    private final boolean retryable;

    CommonErrorCode(String code, int httpStatus, String message,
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
