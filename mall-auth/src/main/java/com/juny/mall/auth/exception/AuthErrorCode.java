package com.juny.mall.auth.exception;


import com.juny.mall.comm.api.ErrorCode;

/**
 * 认证授权错误码（BB=06）。
 * <p>
 * 本枚举覆盖管理员和 C 端消费者的认证场景，CCC 按子段划分：
 * <ul>
 *   <li>001~099：管理员登录</li>
 *   <li>100~199：C 端登录（当前未实现，预留）</li>
 *   <li>200~299：刷新令牌、MFA 等通用认证（当前未实现，预留）</li>
 * </ul>
 * 用户资料 CRUD 的错误码在 mall-user 的 UserErrorCode（BB=01），不在本枚举中。
 * <p>
 * 码值只增不改，废弃场景标记 @Deprecated 但保留枚举成员。
 * Created by jun.Y on 2026/12/13
 */
public enum AuthErrorCode implements ErrorCode {

    // ===== 管理员登录：客户端错误（CCC 001~099） =====
    LOGIN_PARAM_INVALID("106001", 400, "登录参数不合法", LogLevel.WARN, false),
    TOKEN_EXPIRED("106003", 401, "登录已过期，请重新登录", LogLevel.WARN, false),
    TOKEN_INVALID("106004", 401, "登录凭证无效", LogLevel.WARN, false),

    // ===== 管理员登录：业务错误（CCC 001~099） =====
    LOGIN_FAILED("206001", 401, "用户名或密码错误", LogLevel.WARN, false),
    ACCOUNT_LOCKED("206002", 423, "账号已锁定，请15分钟后再试", LogLevel.WARN, false),
    ACCOUNT_DISABLED("206003", 403, "账号已被禁用，请联系管理员", LogLevel.WARN, false),

    // ===== 管理员登录：系统错误（CCC 001~099） =====
    TOKEN_GENERATE_FAILED("306001", 500, "Token 生成失败", LogLevel.ERROR, true),
    AUTH_DB_ERROR("306002", 500, "认证数据操作失败", LogLevel.ERROR, true),
    USER_SERVICE_UNAVAILABLE("306003", 503, "用户服务暂时不可用", LogLevel.ERROR, true);

    // ===== C 端登录（CCC 100~199，当前未实现，预留） =====
    // SMS_CODE_INVALID      ("106100", 400, "短信验证码错误或已过期",      LogLevel.WARN,  false),
    // CUSTOMER_LOGIN_FAILED ("206100", 401, "手机号或验证码错误",           LogLevel.WARN,  false),
    // SMS_SEND_TOO_FREQUENT ("206101", 429, "短信发送过于频繁，请稍后再试",  LogLevel.WARN,  false),
    // SOCIAL_LOGIN_FAILED   ("206102", 401, "第三方登录失败",              LogLevel.WARN,  false),
    // REFRESH_TOKEN_INVALID ("206200", 401, "刷新令牌无效",                LogLevel.WARN,  false),
    // REFRESH_TOKEN_EXPIRED ("206201", 401, "刷新令牌已过期，请重新登录",   LogLevel.WARN,  false),

    private final String code;
    private final int httpStatus;
    private final String message;
    private final LogLevel logLevel;
    private final boolean retryable;

    AuthErrorCode(String code, int httpStatus, String message,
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