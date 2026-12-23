package com.juny.mall.user.exception;


import com.juny.mall.comm.api.ErrorCode;

/**
 * 用户中心错误码（BB=01）。
 * 只覆盖用户资料 CRUD，认证相关码值在 mall-auth 的 AuthErrorCode（BB=06）。
 * Created by jun.Y on 2026/12/15
 */
public enum UserErrorCode implements ErrorCode {

    USER_PARAM_INVALID("101001", 400, "用户参数不合法", LogLevel.WARN, false),
    ADDRESS_PARAM_INVALID("101002", 400, "地址参数不合法", LogLevel.WARN, false),

    USER_NOT_FOUND("201001", 404, "用户不存在", LogLevel.WARN, false),
    PHONE_ALREADY_EXISTS("201002", 409, "该手机号已注册", LogLevel.WARN, false),
    EMAIL_ALREADY_EXISTS("201003", 409, "该邮箱已注册", LogLevel.WARN, false),
    ADDRESS_NOT_FOUND("201004", 404, "收货地址不存在", LogLevel.WARN, false),
    ADDRESS_LIMIT_EXCEEDED("201005", 409, "收货地址数量已达上限", LogLevel.WARN, false),
    OLD_PASSWORD_ERROR("201006", 400, "原密码错误", LogLevel.WARN, false),
    SOCIAL_ALREADY_BOUND("201007", 409, "该社交账号已被绑定", LogLevel.WARN, false),
    SOCIAL_NOT_BOUND("201008", 404, "未绑定该社交账号", LogLevel.WARN, false),
    USER_DISABLED("201009", 403, "用户已被禁用", LogLevel.WARN, false),
    CUSTOMER_NOT_FOUND("201010", 404, "消费者账号不存在", LogLevel.WARN, false),

    USER_DB_ERROR("301001", 500, "用户数据操作失败", LogLevel.ERROR, true),
    ADDRESS_DB_ERROR("301002", 500, "地址数据操作失败", LogLevel.ERROR, true);

    private final String code;
    private final int httpStatus;
    private final String message;
    private final LogLevel logLevel;
    private final boolean retryable;

    UserErrorCode(String code, int httpStatus, String message,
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