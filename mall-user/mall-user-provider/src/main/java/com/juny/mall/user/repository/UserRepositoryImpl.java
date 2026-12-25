package com.juny.mall.user.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.juny.mall.user.infrastructure.persistence.mapper.AdminUserMapper;
import com.juny.mall.user.infrastructure.persistence.mapper.CustomerAddressMapper;
import com.juny.mall.user.infrastructure.persistence.mapper.CustomerMapper;
import com.juny.mall.user.infrastructure.persistence.mapper.CustomerSocialMapper;
import com.juny.mall.user.infrastructure.persistence.po.AdminUserPO;
import com.juny.mall.user.infrastructure.persistence.po.CustomerAddressPO;
import com.juny.mall.user.infrastructure.persistence.po.CustomerPO;
import com.juny.mall.user.infrastructure.persistence.po.CustomerSocialPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
@Repository
@RequiredArgsConstructor
public class UserRepositoryImpl implements UserRepository {

    private final AdminUserMapper adminUserMapper;
    private final CustomerMapper customerMapper;
    private final CustomerAddressMapper addressMapper;
    private final CustomerSocialMapper socialMapper;

    @Override
    public Optional<AdminUserPO> findAdminForLogin(String username) {
        return Optional.ofNullable(adminUserMapper.selectForLogin(username));
    }

    @Override
    public AdminUserPO findAdminForLoginById(Long adminId) {
        return adminUserMapper.selectById(adminId);
    }

    @Override
    public Optional<AdminUserPO> findAdminById(Long adminId) {
        return Optional.ofNullable(adminUserMapper.selectDetailById(adminId));
    }

    @Override
    public void updateAdminLoginState(AdminUserPO admin) {
        adminUserMapper.updateById(admin);
    }

    @Override
    public void updateAdminLastLogin(Long adminId, String clientIp) {
        AdminUserPO update = new AdminUserPO();
        update.setId(adminId);
        update.setLastLoginAt(LocalDateTime.now());
        update.setLastLoginIp(clientIp);
        adminUserMapper.updateById(update);
    }

    @Override
    public void updateAdminProfile(AdminUserPO admin) {
        adminUserMapper.updateById(admin);
    }

    @Override
    public Optional<CustomerPO> findCustomerById(Long customerId) {
        return Optional.ofNullable(customerMapper.selectDetailById(customerId));
    }

    @Override
    public Optional<CustomerPO> findCustomerForLoginByPhone(String phone) {
        return Optional.ofNullable(customerMapper.selectForLoginByPhone(phone));
    }

    @Override
    public void updateCustomerProfile(CustomerPO customer) {
        customerMapper.updateById(customer);
    }

    @Override
    public void updateCustomerPassword(Long customerId, String passwordHash) {
        CustomerPO update = new CustomerPO();
        update.setId(customerId);
        update.setPassword(passwordHash);
        customerMapper.updateById(update);
    }

    @Override
    public List<CustomerAddressPO> listAddresses(Long customerId) {
        return addressMapper.selectByCustomerId(customerId);
    }

    @Override
    public void saveAddress(CustomerAddressPO address) {
        addressMapper.insert(address);
    }

    @Override
    public void deleteAddress(Long customerId, Long addressId) {
        addressMapper.delete(Wrappers.<CustomerAddressPO>lambdaQuery()
                .eq(CustomerAddressPO::getId, addressId)
                .eq(CustomerAddressPO::getCustomerId, customerId));
    }

    @Override
    public long countAddresses(Long customerId) {
        return addressMapper.selectCount(Wrappers.<CustomerAddressPO>lambdaQuery()
                .eq(CustomerAddressPO::getCustomerId, customerId));
    }

    @Override
    public void clearDefaultAddress(Long customerId) {
        CustomerAddressPO update = new CustomerAddressPO();
        update.setIsDefault(0);
        addressMapper.update(update, Wrappers.<CustomerAddressPO>lambdaQuery()
                .eq(CustomerAddressPO::getCustomerId, customerId)
                .eq(CustomerAddressPO::getIsDefault, 1));
    }

    @Override
    public CustomerAddressPO findAddressById(Long customerId, Long addressId) {
        return addressMapper.selectByIdAndCustomerId(customerId, addressId);
    }

    @Override
    public void updateAddress(CustomerAddressPO address) {
        addressMapper.updateById(address);
    }

    @Override
    public Optional<CustomerSocialPO> findSocial(Long customerId, String provider) {
        return Optional.ofNullable(
                socialMapper.selectByCustomerAndProvider(customerId, provider));
    }

    @Override
    public Optional<CustomerSocialPO> findSocialByOpenId(String provider, String openId) {
        return Optional.ofNullable(
                socialMapper.selectByProviderAndOpenId(provider, openId));
    }

    @Override
    public void saveSocial(CustomerSocialPO social) {
        socialMapper.insert(social);
    }

    @Override
    public void deleteSocial(Long customerId, String provider) {
        socialMapper.delete(Wrappers.<CustomerSocialPO>lambdaQuery()
                .eq(CustomerSocialPO::getCustomerId, customerId)
                .eq(CustomerSocialPO::getProvider, provider));
    }
}