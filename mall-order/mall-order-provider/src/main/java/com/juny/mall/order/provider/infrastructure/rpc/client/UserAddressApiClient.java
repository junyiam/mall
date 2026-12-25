package com.juny.mall.order.provider.infrastructure.rpc.client;

import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.order.provider.application.port.AddressPort;
import com.juny.mall.order.provider.domain.model.valueobject.ReceiverInfo;
import com.juny.mall.order.provider.exception.OrderErrorCode;
import com.juny.mall.user.api.UserApi;
import com.juny.mall.user.api.dto.request.ListAddressRequest;
import com.juny.mall.user.api.dto.response.AddressPageResponse;
import com.juny.mall.user.api.dto.response.AddressResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.dubbo.rpc.RpcException;
import org.springframework.stereotype.Component;

/**
 * 用户中心地址查询客户端，实现 {@link AddressPort} 并承担防腐层翻译。
 * <p>
 * mall-user-api 暂未提供「按 addressId 查单条地址」的接口，这里先拉取该用户的
 * 地址列表再按 addressId 过滤；地址不存在或不属于该用户时返回 {@code null}，
 * 由应用层翻译为 {@code ADDRESS_INVALID}。
 * <p>
 * Created by jun.Y on 2026/12/25
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserAddressApiClient implements AddressPort {

    @DubboReference(version = "1.0.0", timeout = 2000, retries = 1, check = false)
    private UserApi userApi;

    @Override
    public ReceiverInfo getReceiverInfo(Long userId, Long addressId) {
        if (userId == null || addressId == null || addressId <= 0) {
            return null;
        }
        try {
            AddressPageResponse page =
                    userApi.listAddresses(new ListAddressRequest(userId));
            if (page == null || page.addresses() == null) {
                return null;
            }
            return page.addresses().stream()
                    .filter(address -> addressId.equals(address.addressId()))
                    .findFirst()
                    .map(UserAddressApiClient::toReceiver)
                    .orElse(null);
        } catch (RpcException e) {
            log.error("user listAddresses failed, userId={}, addressId={}",
                    userId, addressId, e);
            if (e.isTimeout()) {
                throw new SystemException(OrderErrorCode.USER_SERVICE_TIMEOUT, e);
            }
            throw new SystemException(OrderErrorCode.USER_SERVICE_UNAVAILABLE, e);
        } catch (BizException | SystemException e) {
            throw e;
        } catch (Exception e) {
            log.error("user address unexpected error, userId={}, addressId={}",
                    userId, addressId, e);
            throw new SystemException(OrderErrorCode.USER_SERVICE_UNAVAILABLE, e);
        }
    }

    private static ReceiverInfo toReceiver(AddressResponse address) {
        return new ReceiverInfo(
                address.receiverName(),
                address.receiverPhone(),
                address.province(),
                address.city(),
                address.district(),
                address.detail());
    }
}
