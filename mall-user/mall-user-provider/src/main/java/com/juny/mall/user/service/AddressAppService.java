package com.juny.mall.user.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.id.SnowflakeIdGenerator;
import com.juny.mall.user.api.dto.request.AddAddressRequest;
import com.juny.mall.user.api.dto.response.AddressResponse;
import com.juny.mall.user.exception.UserErrorCode;
import com.juny.mall.user.infrastructure.persistence.po.CustomerAddressPO;
import com.juny.mall.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
@Service
@RequiredArgsConstructor
public class AddressAppService {

    private static final long MAX_ADDRESS_COUNT = 20;

    private final UserRepository userRepository;
    private final SnowflakeIdGenerator idGen;

    public List<AddressResponse> listAddress(Long customerId) {
        return userRepository.listAddresses(customerId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public AddressResponse addAddress(AddAddressRequest request) {
        long count = userRepository.countAddresses(request.customerId());
        if (count >= MAX_ADDRESS_COUNT) {
            throw new BizException(UserErrorCode.ADDRESS_LIMIT_EXCEEDED);
        }

        boolean isDefault = Boolean.TRUE.equals(request.isDefault());
        if (isDefault || count == 0) {
            // 设为默认或第一条地址：先清除旧默认，避免一个用户多个默认
            userRepository.clearDefaultAddress(request.customerId());
            isDefault = true;
        }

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
        address.setCreatedAt(LocalDateTime.now());
        address.setUpdatedAt(LocalDateTime.now());

        userRepository.saveAddress(address);
        return toResponse(address);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteAddress(Long customerId, Long addressId) {
        long count = userRepository.countAddresses(customerId);
        if (count == 0) {
            throw new BizException(UserErrorCode.ADDRESS_NOT_FOUND);
        }
        userRepository.deleteAddress(customerId, addressId);
    }


    private AddressResponse toResponse(CustomerAddressPO po) {
        return new AddressResponse(
                po.getId(), po.getReceiverName(), po.getReceiverPhone(),
                po.getProvince(), po.getCity(), po.getDistrict(),
                po.getDetail(), po.getTag(), po.getIsDefault() == 1,
                po.getCreatedAt()
        );
    }
}
