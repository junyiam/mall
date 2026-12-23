package com.juny.mall.comm.exception;


import com.juny.mall.comm.api.ErrorCode;

/**
 * 业务异常。用于客户端可修正的问题：参数校验失败、业务规则不满足。
 * 与 SystemException 的区别：BizException 是客户端可修正的问题，
 * SystemException 是客户端无法修正、需要运维介入的问题。
 * 构造时必须传入实现了 ErrorCode 的枚举，码值第一位应为 1 或 2。
 * Created by jun.Y on 2026/12/11
 */
public class BizException extends RuntimeException {

    private final ErrorCode errorCode;

    /**
     * 仅携带错误码，消息使用错误码的默认文案。
     * 适用于不需要额外上下文的场景。
     */
    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    /**
     * 携带错误码和自定义消息。
     * 自定义消息只进日志，不返回给前端——前端始终使用 errorCode.getMessage()。
     * 适用于需要在日志中记录“哪个字段校验失败、哪个业务规则不满足”的场景。
     */
    public BizException(ErrorCode errorCode, String detail) {
        super(detail);
        this.errorCode = errorCode;
    }

    /**
     * 携带错误码、自定义消息和原始异常。
     * 适用于需要保留底层异常链的场景（如参数解析失败、JSON 反序列化失败）。
     */
    public BizException(ErrorCode errorCode, String detail, Throwable cause) {
        super(detail, cause);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
