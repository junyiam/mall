package com.juny.mall.comm.dubbo.filter;


import com.juny.mall.comm.api.ErrorCode;
import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.*;
import org.slf4j.MDC;

/**
 *
 * Dubbo 错误码透传过滤器。
 * <p>
 * 挂在 Provider 侧，通过 {@code order = -10000} 保证在原生 {@code ExceptionFilter} 之前执行，
 * 读取 {@code result} 中的 {@code BizException} / {@code SystemException}，
 * 将其错误码写入 {@code RpcContext.getServerContext()} 的 attachment，消费方通过
 * {@code RpcContext.getServerContext().getAttachment(...)} 读取。
 * <p>
 * <b>不覆盖原生 ExceptionFilter</b>：SPI 配置名用 {@code errorCodeFilter} 而非 {@code exception}。
 * 原生 ExceptionFilter 继续负责异常类型的传播（声明的异常原样抛出，未声明的包装为 {@code RuntimeException}），
 * 本过滤器只补充错误码透传，两者协作而非替代。
 * 如果覆盖了{@code exception}，未声明异常将不再被包装，消费方可能因类路径中缺少异常类而反序列化失败。
 * Created by jun.Y on 2026/12/15
 */
@Slf4j
@Activate(group = CommonConstants.PROVIDER, order = -10000)
public class ErrorCodeFilter implements Filter {

    /**
     * 异常链遍历深度上限，防止循环引用
     */
    private static final int MAX_CAUSE_DEPTH = 10;

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        Result result;
        try {
            result = invoker.invoke(invocation);
        } catch (RpcException e) {
            throw e;
        } catch (Throwable t) {
            log.error("unexpected throwable in dubbo provider, service={}, method={}",
                    invoker.getInterface().getName(), invocation.getMethodName(), t);
            throw new RpcException(RpcException.UNKNOWN_EXCEPTION,
                    "unexpected provider error", t);
        }

        if (!result.hasException()) {
            return result;
        }

        Throwable exception = result.getException();
        ErrorCode errorCode = extractErrorCode(exception);

        if (errorCode != null) {
            writeAttachment(errorCode);
            logByLevel(errorCode, exception, invoker, invocation);
        } else {
            log.error("non-standard exception in dubbo provider, service={}, method={}",
                    invoker.getInterface().getName(), invocation.getMethodName(), exception);
        }

        return result;
    }

    /**
     * 沿异常链查找 {@link BizException} 或 {@link SystemException}，提取其错误码。
     * 支持异常被框架或业务代码包装在 {@code cause} 链中的情况。
     * 找不到返回 {@code null}， 由调用方决定日志级别。
     */
    private ErrorCode extractErrorCode(Throwable exception) {
        Throwable current = exception;
        int depth = 0;
        while (current != null && depth < MAX_CAUSE_DEPTH) {
            if (current instanceof BizException biz) {
                return biz.getErrorCode();
            }
            if (current instanceof SystemException sys) {
                return sys.getErrorCode();
            }
            current = current.getCause();
            depth++;
        }
        return null;
    }

    /**
     * 将错误码写入 {@code RpcContext.getServerContext()}，随响应回传给消费方。
     * 写入四个键：error.code、error.category、error.retryable、trace.id
     */
    private void writeAttachment(ErrorCode errorCode) {
        RpcContext.getServerContext()
                .setAttachment(AuthConstants.ATTACHMENT_ERROR_CODE, errorCode.getCode())
                .setAttachment(AuthConstants.ATTACHMENT_ERROR_CATEGORY,
                        errorCode.category().name())
                .setAttachment(AuthConstants.ATTACHMENT_ERROR_RETRYABLE,
                        String.valueOf(errorCode.isRetryable()));
        String traceId = MDC.get(AuthConstants.MDC_TRACE_ID);
        if (traceId != null && !traceId.isBlank()) {
            RpcContext.getServerContext()
                    .setAttachment(AuthConstants.ATTACHMENT_TRACE_ID, traceId);
        }
    }

    /**
     * 按错误码的 {@code LogLevel} 决定日志级别。
     * WARN：客户端可修正的，只记录不告警。
     * ERROR：系统/下游故障，需要告警和完整堆栈。
     */
    private void logByLevel(ErrorCode errorCode, Throwable exception,
                            Invoker<?> invoker, Invocation invocation) {
        String service = invoker.getInterface().getName();
        String method = invocation.getMethodName();

        if (errorCode.getLogLevel() == ErrorCode.LogLevel.WARN) {
            log.warn("biz error in dubbo provider, service={}, method={}, code={}, msg={}",
                    service, method, errorCode.getCode(), exception.getMessage());
        } else {
            log.error("system error in dubbo provider, service={}, method={}, code={}",
                    service, method, errorCode.getCode(), exception);
        }
    }
}
