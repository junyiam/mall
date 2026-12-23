package com.juny.mall.comm.exception;


import com.juny.mall.comm.api.ErrorCode;

/**
 * 系统异常。用于系统内部错误、下游服务失败、依赖组件故障。
 * 与 BizException 的区别：BizException 是客户端可修正的问题，
 * SystemException 是客户端无法修正、需要运维介入的问题。
 * 构造时必须传入实现了 ErrorCode 的枚举，码值第一位应为 3 或 4。
 * Created by jun.Y on 2026/12/11
 */
public class SystemException extends RuntimeException {

    private final ErrorCode errorCode;

    public SystemException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public SystemException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.getMessage(), cause);
        this.errorCode = errorCode;
    }

    /**
     * 允许携带技术细节，但该细节只进日志，不返回给前端。
     * 全局异常处理器使用 errorCode.getMessage() 作为对外文案。
     */
    public SystemException(ErrorCode errorCode, String detail, Throwable cause) {
        super(detail, cause);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
