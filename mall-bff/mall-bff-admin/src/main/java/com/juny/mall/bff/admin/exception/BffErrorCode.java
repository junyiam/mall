package com.juny.mall.bff.admin.exception;


import com.juny.mall.comm.api.ErrorCode;

/**
 * BFF 层错误码（BB=00，与 mall-comm 的通用错误码共用领域段，
 * 但由 BFF 自己定义，避免污染 mall-comm）。
 * Created by jun.Y on 2026/12/12
 */
public enum BffErrorCode implements ErrorCode {

    RPC_TIMEOUT("100504", 504, "下游服务响应超时，请稍后重试", LogLevel.WARN, true),

    RPC_UNAVAILABLE("100503", 503, "下游服务暂时不可用，请稍后重试", LogLevel.WARN, true),

    DOWNSTREAM_BIZ_ERROR("100502", 502, "业务处理失败，请稍后重试", LogLevel.WARN, false),

    AUDIT_FAILED("100501", 500, "审计记录失败", LogLevel.ERROR, false),

    PERMISSION_CACHE_MISS("100507", 500, "权限缓存加载失败", LogLevel.ERROR, true);

    private final String code;
    private final int httpStatus;
    private final String message;
    private final LogLevel logLevel;
    private final boolean retryable;

    BffErrorCode(String code, int httpStatus, String message,
                 LogLevel logLevel, boolean retryable) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
        this.logLevel = logLevel;
        this.retryable = retryable;
    }

    @Override
    public String getCode() {return code;}

    @Override
    public String getMessage() {return message;}

    @Override
    public int getHttpStatus() {return httpStatus;}

    @Override
    public LogLevel getLogLevel() {return logLevel;}

    @Override
    public boolean isRetryable() {return retryable;}
}