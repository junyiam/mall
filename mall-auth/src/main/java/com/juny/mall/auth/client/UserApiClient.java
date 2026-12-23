package com.juny.mall.auth.client;


import com.juny.mall.auth.exception.AuthErrorCode;
import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.user.api.UserApi;
import com.juny.mall.user.api.dto.request.GetAdminPermissionRequest;
import com.juny.mall.user.api.dto.request.GetLoginUserRequest;
import com.juny.mall.user.api.dto.request.RecordLoginFailureRequest;
import com.juny.mall.user.api.dto.request.RecordLoginSuccessRequest;
import com.juny.mall.user.api.dto.response.AdminPermissionResponse;
import com.juny.mall.user.api.dto.response.LoginUserResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Supplier;

/**
 * mall-user-provider Dubbo 客户端
 * <p>
 * 异常翻译规则
 * <ul>
 *     <li>RpcException（超时、无 Provider、网络错误）-> USER_SERVICE_UNAVAILABLE</li>
 *     <li>下游错误不透传：登录接口暴露用户是否存在，由 {@code AdminAuthService}
 *         根据返回值决定抛 LOGIN_FAILED 还是 ACCOUNT_DISABLED</li>
 *     <li>本服务内部抛出的 {@code BizException / SystemException} 直接透传</li>
 * </ul>
 * <p>
 * Created by jun.Y on 2026/12/16
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserApiClient {

    @DubboReference(version = "1.0.0", timeout = 1000, retries = 0,
            cluster = "failfast", check = false)
    private UserApi userApi;

    /**
     * 登录：返回认证所需数据。不用不存在返回 null，不抛异常。
     */
    public LoginUserResponse getUserForLogin(String username) {
        return invokeWithContext("getUserForLogin",
                () -> userApi.getUserForLogin(new GetLoginUserRequest(username)));
    }

    public void recordLoginFailure(Long adminId) {
        invokeWithContext("recordLoginFailure", () -> {
            userApi.recordLoginFailure(new RecordLoginFailureRequest(adminId));
            return null;
        });
    }

    public void recordLoginSuccess(Long adminId, String clientIp) {
        invokeWithContext("recordLoginSuccess", () -> {
            userApi.recordLoginSuccess(new RecordLoginSuccessRequest(adminId, clientIp));
            return null;
        });
    }

    public List<String> getAdminPermissions(Long adminId) {
        AdminPermissionResponse response = invokeWithContext("getAdminPermissions",
                () -> userApi.getAdminPermissions(new GetAdminPermissionRequest(adminId)));
        if (response == null || response.permissions() == null) {
            return List.of();
        }
        return response.permissions();
    }

    private <T> T invokeWithContext(String operation, Supplier<T> supplier) {
        try {
            return supplier.get();
        } catch (RpcException e) {
            log.error("mall-user-provider {} failed, traceId={}", operation,
                    MDC.get(AuthConstants.MDC_TRACE_ID));

            String remoteCode = RpcContext.getServerContext()
                    .getAttachment(AuthConstants.ATTACHMENT_ERROR_CODE);
            if (remoteCode != null) {
                log.warn("mall-user {} returned business error code={}，" +
                                "treating as service unavailable in login flow",
                        operation, remoteCode);
            }
            throw new SystemException(AuthErrorCode.USER_SERVICE_UNAVAILABLE, e);
        } catch (BizException | SystemException e) {
            throw e;
        } catch (Exception e) {
            log.error("mall-user {} unexcepted error", operation, e);
            throw new SystemException(AuthErrorCode.USER_SERVICE_UNAVAILABLE, e);
        } finally {
            RpcContext.removeClientAttachment();
            RpcContext.removeServerContext();
        }
    }

}
