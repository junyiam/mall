package com.juny.mall.user.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.id.SnowflakeIdGenerator;
import com.juny.mall.user.api.dto.request.AddAddressRequest;
import com.juny.mall.user.api.dto.request.DeleteAddressRequest;
import com.juny.mall.user.api.dto.request.ListAddressRequest;
import com.juny.mall.user.api.dto.response.AddressPageResponse;
import com.juny.mall.user.api.dto.response.AddressResponse;
import com.juny.mall.user.exception.UserErrorCode;
import com.juny.mall.user.infrastructure.persistence.po.CustomerAddressPO;
import com.juny.mall.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 收货地址用例。
 * <p>
 * <b>地址数量上限</b>：每个消费者最多 {@code MAX_ADDRESS_COUNT=20} 条地址，
 * 超过抛 {@code ADDRESS_LIMIT_EXCEEDED}（201005）。
 * <b>默认地址</b>：
 * <ul>
 *   <li>第一条地址自动设为默认——避免消费者下单时无默认地址可选</li>
 *   <li>设置新默认时先清除旧默认——保证每个消费者最多一个默认地址</li>
 * </ul>
 * <b>删除</b>：逻辑删除，不影响历史订单——订单中的地址是下单时的快照。
 * <b>事务边界</b>：由本类声明，仓储的 {@code saveAddress}/{@code deleteAddress}
 * 加入此事务。
 *
 * Created by jun.Y on 2026/12/15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AddressAppService {

    /** 每个消费者的地址数量上限 */
    private static final long MAX_ADDRESS_COUNT = 20;

    private final UserRepository userRepository;
    private final SnowflakeIdGenerator idGen;
    private final Clock clock;

    // ==================== 查询 ====================

    /**
     * 查询消费者的收货地址列表，默认地址排在首位，按创建时间倒序。
     * 消费者不存在或无地址时返回空列表，不抛异常。
     */
    public AddressPageResponse listAddresses(ListAddressRequest request) {
        List<CustomerAddressPO> addresses =
                userRepository.listAddresses(request.customerId());
        List<AddressResponse> items = addresses.stream()
                .map(this::toResponse)
                .toList();
        return new AddressPageResponse(items);
    }

    /**
     * 按地址ID查询单条地址。
     * 地址不存在或不属于该消费者时返回 null，不抛异常。
     * 供订单服务下单时读取地址快照——调 {@code UserApi.getUserAddress}。
     */
    public AddressResponse getAddress(Long customerId, Long addressId) {
        CustomerAddressPO po = userRepository.findAddressById(customerId, addressId);
        if (po == null) {
            return null;
        }
        return toResponse(po);
    }

    // ==================== 新增 ====================

    /**
     * 新增收货地址。
     * <ul>
     *   <li>地址数量达到上限抛 {@code ADDRESS_LIMIT_EXCEEDED}（201005）</li>
     *   <li>设为默认或第一条地址时，自动清除旧默认并设为默认</li>
     * </ul>
     */
    @Transactional(rollbackFor = Exception.class)
    public AddressResponse addAddress(AddAddressRequest request) {
        long count = userRepository.countAddresses(request.customerId());
        if (count >= MAX_ADDRESS_COUNT) {
            log.warn("address limit exceeded, customerId={}, count={}",
                    request.customerId(), count);
            throw new BizException(UserErrorCode.ADDRESS_LIMIT_EXCEEDED);
        }

        boolean isDefault = Boolean.TRUE.equals(request.isDefault());
        if (isDefault || count == 0) {
            // 设为默认或第一条地址：先清除旧默认，避免一个用户多个默认
            userRepository.clearDefaultAddress(request.customerId());
            isDefault = true;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        CustomerAddressPO address = new CustomerAddressPO();
        address.setId(idGen.nextId());
        address.setCustomerId(request.customerId());
        address.setReceiverName(request.receiverName());
        address.setReceiverPhone(request.receiverPhone());
        address.setProvince(request.province());
        address.setCity(request.city());
        address.setDistrict(request.district());
        address.setDetail(request.detail());
        address.setTag(request.tag());
        address.setIsDefault(isDefault ? 1 : 0);
        address.setCreatedAt(now);
        address.setUpdatedAt(now);

        userRepository.saveAddress(address);

        log.info("address added, customerId={}, addressId={}, isDefault={}",
                request.customerId(), address.getId(), isDefault);
        return toResponse(address);
    }

    // ==================== 修改 ====================

    /**
     * 设置默认地址。
     * 先清除该消费者的旧默认地址，再把目标地址设为默认。
     * 地址不存在或不属于该消费者时抛 {@code ADDRESS_NOT_FOUND}（201004）。
     */
    @Transactional(rollbackFor = Exception.class)
    public void setDefaultAddress(Long customerId, Long addressId) {
        CustomerAddressPO address = userRepository.findAddressById(customerId, addressId);
        if (address == null) {
            throw new BizException(UserErrorCode.ADDRESS_NOT_FOUND);
        }
        userRepository.clearDefaultAddress(customerId);
        address.setIsDefault(1);
        address.setUpdatedAt(LocalDateTime.now(clock));
        userRepository.updateAddress(address);
        log.info("default address set, customerId={}, addressId={}",
                customerId, addressId);
    }

    /**
     * 更新地址信息。
     * 只更新非 null 字段；isDefault 为 true 时清除旧默认。
     * 地址不存在或不属于该消费者时抛 {@code ADDRESS_NOT_FOUND}（201004）。
     */
    @Transactional(rollbackFor = Exception.class)
    public AddressResponse updateAddress(Long customerId, Long addressId,
                                         String receiverName, String receiverPhone,
                                         String province, String city, String district,
                                         String detail, String tag, Boolean isDefault) {
        CustomerAddressPO address = userRepository.findAddressById(customerId, addressId);
        if (address == null) {
            throw new BizException(UserErrorCode.ADDRESS_NOT_FOUND);
        }

        if (receiverName != null) address.setReceiverName(receiverName);
        if (receiverPhone != null) address.setReceiverPhone(receiverPhone);
        if (province != null) address.setProvince(province);
        if (city != null) address.setCity(city);
        if (district != null) address.setDistrict(district);
        if (detail != null) address.setDetail(detail);
        if (tag != null) address.setTag(tag);

        if (Boolean.TRUE.equals(isDefault)) {
            userRepository.clearDefaultAddress(customerId);
            address.setIsDefault(1);
        }

        address.setUpdatedAt(LocalDateTime.now(clock));
        userRepository.updateAddress(address);
        return toResponse(address);
    }

    // ==================== 删除 ====================

    /**
     * 删除收货地址（逻辑删除）。
     * 地址不存在或不属于该消费者时抛 {@code ADDRESS_NOT_FOUND}（201004）。
     * 删除的是当前默认地址时，不影响历史订单——订单中的地址是快照。
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteAddress(DeleteAddressRequest request) {
        long count = userRepository.countAddresses(request.customerId());
        if (count == 0) {
            throw new BizException(UserErrorCode.ADDRESS_NOT_FOUND);
        }
        userRepository.deleteAddress(request.customerId(), request.addressId());
        log.info("address deleted, customerId={}, addressId={}",
                request.customerId(), request.addressId());
    }

    // ==================== 转换 ====================

    private AddressResponse toResponse(CustomerAddressPO po) {
        return new AddressResponse(
                po.getId(), po.getReceiverName(), po.getReceiverPhone(),
                po.getProvince(), po.getCity(), po.getDistrict(),
                po.getDetail(), po.getTag(), po.getIsDefault() == 1,
                po.getCreatedAt());
    }
}