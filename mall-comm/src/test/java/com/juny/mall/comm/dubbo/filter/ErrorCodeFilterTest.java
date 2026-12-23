package com.juny.mall.comm.dubbo.filter;

import com.juny.mall.comm.api.CommonErrorCode;
import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import org.apache.dubbo.rpc.AppResponse;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * ErrorCodeFilter 单元测试：错误码提取、attachment 透传与异常透传。
 * Created by jun.Y on 2026/12/15
 */
class ErrorCodeFilterTest {

    private final ErrorCodeFilter filter = new ErrorCodeFilter();
    private final Invoker<?> invoker = mock(Invoker.class);
    private final Invocation invocation = mock(Invocation.class);

    @BeforeEach
    void setUp() {
        RpcContext.getServerContext().clearAttachments();
        when(invoker.getInterface()).thenReturn((Class) Runnable.class);
        when(invocation.getMethodName()).thenReturn("run");
    }

    @Test
    void bizExceptionWritesCodeAttachments() throws Exception {
        AppResponse response = new AppResponse();
        response.setException(new BizException(CommonErrorCode.PARAM_INVALID));
        when(invoker.invoke(invocation)).thenReturn(response);

        Result result = filter.invoke(invoker, invocation);

        assertSame(response, result);
        assertEquals("100400", attachment(AuthConstants.ATTACHMENT_ERROR_CODE));
        assertEquals("CLIENT", attachment(AuthConstants.ATTACHMENT_ERROR_CATEGORY));
        assertEquals("false", attachment(AuthConstants.ATTACHMENT_ERROR_RETRYABLE));
    }

    @Test
    void systemExceptionWritesRetryableAttachment() throws Exception {
        AppResponse response = new AppResponse();
        response.setException(new SystemException(CommonErrorCode.SERVICE_UNAVAILABLE));
        when(invoker.invoke(invocation)).thenReturn(response);

        filter.invoke(invoker, invocation);

        assertEquals("300503", attachment(AuthConstants.ATTACHMENT_ERROR_CODE));
        assertEquals("SYSTEM", attachment(AuthConstants.ATTACHMENT_ERROR_CATEGORY));
        assertEquals("true", attachment(AuthConstants.ATTACHMENT_ERROR_RETRYABLE));
    }

    @Test
    void wrappedBizExceptionIsExtractedFromCauseChain() throws Exception {
        AppResponse response = new AppResponse();
        response.setException(new RuntimeException(
                new BizException(CommonErrorCode.NOT_FOUND)));
        when(invoker.invoke(invocation)).thenReturn(response);

        filter.invoke(invoker, invocation);

        assertEquals("100404", attachment(AuthConstants.ATTACHMENT_ERROR_CODE));
    }

    @Test
    void normalResultWritesNoAttachment() throws Exception {
        AppResponse response = new AppResponse();
        response.setValue("ok");
        when(invoker.invoke(invocation)).thenReturn(response);

        Result result = filter.invoke(invoker, invocation);

        assertSame(response, result);
        assertNull(attachment(AuthConstants.ATTACHMENT_ERROR_CODE));
    }

    @Test
    void nonStandardExceptionWritesNoAttachmentAndKeepsResult() throws Exception {
        AppResponse response = new AppResponse();
        response.setException(new IllegalStateException("boom"));
        when(invoker.invoke(invocation)).thenReturn(response);

        Result result = filter.invoke(invoker, invocation);

        assertSame(response, result);
        assertNull(attachment(AuthConstants.ATTACHMENT_ERROR_CODE));
    }

    @Test
    void rpcExceptionIsRethrownWithoutWrapping() throws Exception {
        RpcException rpcException = new RpcException(RpcException.TIMEOUT_EXCEPTION, "timeout");
        when(invoker.invoke(invocation)).thenThrow(rpcException);

        RpcException thrown = assertThrows(RpcException.class,
                () -> filter.invoke(invoker, invocation));
        assertSame(rpcException, thrown);
        assertNull(attachment(AuthConstants.ATTACHMENT_ERROR_CODE));
    }

    private String attachment(String key) {
        return RpcContext.getServerContext().getAttachment(key);
    }
}
