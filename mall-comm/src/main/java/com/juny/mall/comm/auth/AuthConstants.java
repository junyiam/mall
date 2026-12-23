package com.juny.mall.comm.auth;

/**
 * 认证、授权与跨服务上下文透传的常量。
 * 收敛服务间的隐式字符串契约，任何一处拼写错误都不会在编译期暴露。
 */
public final class AuthConstants {

    private AuthConstants() {
        throw new UnsupportedOperationException("constants class must not be instantiated");
    }

    // ==================== JWT claims 键名 ====================

    /** 用户ID。管理员取自 t_admin_user.id，消费者取自 t_customer.id */
    public static final String CLAIM_USER_ID = "userId";

    /** 用户名。管理员为登录名，消费者为昵称 */
    public static final String CLAIM_USER_NAME = "userName";

    /** 用户类型，取值见 USER_TYPE_ADMIN / USER_TYPE_CUSTOMER */
    public static final String CLAIM_USER_TYPE = "userType";

    /** 权限点列表。管理员为 RBAC 权限点集合，消费者为空数组 */
    public static final String CLAIM_PERMISSIONS = "permissions";

    // ==================== userType 取值 ====================

    /** 后台管理员。mall-bff-admin 只接受此类型的 token */
    public static final String USER_TYPE_ADMIN = "ADMIN";

    /** C 端消费者。mall-bff-customer 只接受此类型的 token */
    public static final String USER_TYPE_CUSTOMER = "CUSTOMER";

    // ==================== HTTP Header ====================

    /** 认证请求头，值为 Bearer 前缀 + token */
    public static final String AUTH_HEADER = "Authorization";

    /** Bearer token 前缀。末尾包含一个空格，substring 时直接用其 length() */
    public static final String BEARER_PREFIX = "Bearer ";

    /** 链路追踪请求头。网关生成，BFF 与 Provider 透传 */
    public static final String TRACE_HEADER = "X-Trace-Id";

    // ==================== token 类型 ====================

    /** token 类型。登录响应中的 tokenType 字段，与 HTTP Header 的 Bearer 前缀对应 */
    public static final String TOKEN_TYPE_BEARER = "Bearer";

    // ==================== MDC 键名 ====================

    /** 日志上下文中的链路ID。必须与 logging.pattern 中的 %X{traceId} 一致 */
    public static final String MDC_TRACE_ID = "traceId";

    /** 日志上下文中的操作人ID。由 JwtAuthenticationFilter 写入 */
    public static final String MDC_OPERATOR_ID = "operatorId";

    // ==================== Dubbo attachment 键名 ====================

    /** 操作人ID。mall-bff-admin 发起 RPC 时写入，Provider 读取用于审计 */
    public static final String ATTACHMENT_OPERATOR_ID = "operator.id";

    /** 操作人名称 */
    public static final String ATTACHMENT_OPERATOR_NAME = "operator.name";

    /** 错误码。Provider 的 ErrorCodeFilter 写入，BFF 读取用于透传下游业务错误 */
    public static final String ATTACHMENT_ERROR_CODE = "error.code";

    /** 错误分类。CLIENT / BUSINESS / SYSTEM / THIRD_PARTY */
    public static final String ATTACHMENT_ERROR_CATEGORY = "error.category";

    /** 是否可重试。true / false 字符串 */
    public static final String ATTACHMENT_ERROR_RETRYABLE = "error.retryable";

    /** 链路ID。Provider 回传时携带，便于 BFF 日志关联 */
    public static final String ATTACHMENT_TRACE_ID = "trace.id";
}