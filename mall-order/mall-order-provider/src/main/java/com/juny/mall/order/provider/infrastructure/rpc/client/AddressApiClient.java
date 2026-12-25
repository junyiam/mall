package com.juny.mall.order.provider.infrastructure.rpc.client;


import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.order.provider.application.port.AddressPort;
import com.juny.mall.order.provider.domain.model.valueobject.ReceiverInfo;
import com.juny.mall.order.provider.exception.OrderErrorCode;
import com.juny.mall.user.api.UserApi;
import com.juny.mall.user.api.dto.request.GetUserAddressRequest;
import com.juny.mall.user.api.dto.response.UserAddressResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/**
 * 收货地址 Dubbo 客户端。
 * <p>
 * Created by jun.Y on 2026/12/25
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AddressApiClient implements AddressPort {

    @DubboReference(version = "1.0.0", timeout = 1000, retries = 1,
            check = false)
    private UserApi userApi;

    @Override
    public ReceiverInfo getReceiverInfo(Long userId, Long addressId) {
        // 1. 入口参数校验
        if (userId == null || userId <= 0 || addressId == null || addressId <= 0) {
            log.warn("invalid address query param, userId={}, addressId={}",
                    userId, addressId);
            throw new BizException(OrderErrorCode.ORDER_PARAM_INVALID);
        }
        try {
            // 2. 调下游
            UserAddressResponse resp = userApi.getUserAddress(
                    new GetUserAddressRequest(userId, addressId));
            if (resp == null) {
                log.info("user address not found, userId={}, addressId={}", userId, addressId);
                return null;
            }

            // 3. 防腐层翻译
            return toReceiverInfo(resp);
        } catch (RpcException e) {
            // 4. 框架层异常：超时、无 Provider、网络错误
            log.error("user address query failed, userId={}, addressId={}, traceId={}",
                    userId, addressId, MDC.get(AuthConstants.MDC_TRACE_ID));

            String remoteCode = RpcContext.getServerContext()
                    .getAttachment(AuthConstants.ATTACHMENT_ERROR_CODE);
            if (remoteCode != null) {
                log.warn("user getAddress returned business error code={}, userId={}, addressId={}",
                        remoteCode, userId, addressId);
            }

            if (e.isTimeout()) {
                throw new SystemException(OrderErrorCode.USER_SERVICE_TIMEOUT, e);
            }
            throw new SystemException(OrderErrorCode.USER_SERVICE_UNAVAILABLE, e);
        } catch (BizException | SystemException e) {
            throw e;
        } catch (Exception e) {
            // 6. 其他未预期异常：翻译为用户服务不可用，避免异常冒泡
            log.error("user address query unexpected error, userId={}, addressId={}",
                    userId, addressId, e);
            throw new SystemException(OrderErrorCode.USER_SERVICE_UNAVAILABLE, e);
        } finally {
            // 7. 清理上下文，避免线程利用时的残留
            RpcContext.removeClientAttachment();
            RpcContext.removeServerContext();
        }
    }

    /**
     * 防腐层翻译：{@link UserAddressResponse} → 订单域的 {@link ReceiverInfo}
     */
    private ReceiverInfo toReceiverInfo(UserAddressResponse resp) {
        return new ReceiverInfo(
                resp.receiverName(),
                resp.receiverPhone(),
                resp.province(),
                resp.city(),
                resp.district(),
                resp.detail());
    }
}