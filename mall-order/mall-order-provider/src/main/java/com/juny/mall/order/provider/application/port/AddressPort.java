package com.juny.mall.order.provider.application.port;


import com.juny.mall.order.provider.domain.model.valueobject.ReceiverInfo;

/**
 * 收货地址端口（防腐层）。
 * 应用层依赖此接口而非 mall-user-api 的 DTO—外部契约变更只改实现类。
 * <p>
 * Created by jun.Y on 2026/12/24
 */
public interface AddressPort {

    /**
     * 查询用户指定地址并转为领域值对象。
     * 地址不存在或不属于该用户时返回 null。
     */
    ReceiverInfo getReceiverInfo(Long userId, Long addressId);

}
