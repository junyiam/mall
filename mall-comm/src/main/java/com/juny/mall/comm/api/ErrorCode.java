package com.juny.mall.comm.api;


/**
 * 错误码契约。所有业务服务的错误码枚举必须此接口。
 * 实现类应为 enum，码值一旦发布永久固定，只能追加不能修改。
 * Created by jun.Y on 2026/12/10
 */
public interface ErrorCode {
    /**
     * 错误码，全局唯一，格式 A-BB-CCC 如 202001、302001
     */
    String getCode();

    String getMessage();

    /**
     * 对应的 HTTP 状态码，IFF 层直接使用
     *
     * @return
     */
    int getHttpStatus();

    /**
     * 日志级别：WARN 表示客户端问题，ERROR 表示需要告警
     */
    LogLevel getLogLevel();

    /**
     * 是否可重试：客户端错误为 false, 系统/下游错误按语义决定
     *
     * @return
     */
    boolean isRetryable();

    /**
     * 从码值第一位反解来源层级。
     * 约定：1=客户端，2=业务，3=系统，4=第三方。
     */
    default ErrorCategory category() {
        String code = getCode();
        if (code == null || code.isEmpty()) {
            return ErrorCategory.SYSTEM;
        }
        char first = code.charAt(0);
        if (first < '1' || first > '4') {
            return ErrorCategory.SYSTEM;
        }
        return ErrorCategory.fromDigit(first - '0');
    }

    enum LogLevel {WARN, ERROR}
}
