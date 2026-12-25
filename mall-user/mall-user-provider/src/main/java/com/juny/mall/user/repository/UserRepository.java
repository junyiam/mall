package com.juny.mall.user.repository;

import com.juny.mall.user.infrastructure.persistence.po.AdminUserPO;
import com.juny.mall.user.infrastructure.persistence.po.CustomerAddressPO;
import com.juny.mall.user.infrastructure.persistence.po.CustomerPO;
import com.juny.mall.user.infrastructure.persistence.po.CustomerSocialPO;

import java.util.List;
import java.util.Optional;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
public interface UserRepository {

    // ===== 管理员 =====
    Optional<AdminUserPO> findAdminForLogin(String username);

    AdminUserPO findAdminForLoginById(Long adminId);

    Optional<AdminUserPO> findAdminById(Long adminId);

    void updateAdminLoginState(AdminUserPO admin);

    void updateAdminLastLogin(Long adminId, String clientIp);

    void updateAdminProfile(AdminUserPO admin);

    // ===== 消费者 =====
    Optional<CustomerPO> findCustomerById(Long customerId);

    Optional<CustomerPO> findCustomerForLoginByPhone(String phone);

    void updateCustomerProfile(CustomerPO customer);

    void updateCustomerPassword(Long customerId, String passwordHash);

    // ===== 收货地址 =====
    List<CustomerAddressPO> listAddresses(Long customerId);

    void saveAddress(CustomerAddressPO address);

    void deleteAddress(Long customerId, Long addressId);

    long countAddresses(Long customerId);

    void clearDefaultAddress(Long customerId);

    /** 按地址ID查询音箱地址， 校验归属*/
    CustomerAddressPO findAddressById(Long customerId, Long addressId);

    /** 更新地址信息 */
    void updateAddress(CustomerAddressPO address);

    // ===== 社交绑定 =====
    Optional<CustomerSocialPO> findSocial(Long customerId, String provider);

    Optional<CustomerSocialPO> findSocialByOpenId(String provider, String openId);

    void saveSocial(CustomerSocialPO social);

    void deleteSocial(Long customerId, String provider);
}