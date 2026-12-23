package com.juny.mall.user.application.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.id.SnowflakeIdGenerator;
import com.juny.mall.user.api.dto.request.BindSocialRequest;
import com.juny.mall.user.api.dto.request.ChangePasswordRequest;
import com.juny.mall.user.api.dto.request.UnbindSocialRequest;
import com.juny.mall.user.api.dto.request.UpdateProfileRequest;
import com.juny.mall.user.exception.UserErrorCode;
import com.juny.mall.user.infrastructure.persistence.po.AdminUserPO;
import com.juny.mall.user.infrastructure.persistence.po.CustomerPO;
import com.juny.mall.user.infrastructure.persistence.po.CustomerSocialPO;
import com.juny.mall.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserProfileAppService {

    private static final String USER_TYPE_ADMIN = "ADMIN";
    private static final String USER_TYPE_CUSTOMER = "CUSTOMER";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SnowflakeIdGenerator idGen;

    /**
     * 修改用户资料。只更新非 null 字段。
     * 管理员可改 nickname、avatar、email；消费者可改 nickname、avatar、email、gender、birthday。
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateProfile(UpdateProfileRequest request) {
        if (USER_TYPE_ADMIN.equals(request.userType())) {
            AdminUserPO admin = userRepository.findAdminForLoginById(request.userId());
            if (admin == null) {
                throw new BizException(UserErrorCode.USER_NOT_FOUND);
            }
            if (admin.getStatus() == 0) {
                throw new BizException(UserErrorCode.USER_DISABLED);
            }
            if (request.email() != null) admin.setEmail(request.email());
            if (request.nickname() != null) {
                // AdminUserPO 没有 nickname 字段，用 real_name 承载显示名
                admin.setRealName(request.nickname());
            }
            //if (request.avatar() != null) {
            // t_admin_user 没有 avatar 字段，若表已增加则直接赋值
            // 当前表结构无 avatar 列，这里忽略。生产环境如需头像，应在 t_admin_user 增加 avatar 列
            //}
            userRepository.updateAdminProfile(admin);
            return;
        }

        CustomerPO customer = userRepository.findCustomerById(request.userId())
                .orElseThrow(() -> new BizException(UserErrorCode.CUSTOMER_NOT_FOUND));
        if (customer.getStatus() == 0) {
            throw new BizException(UserErrorCode.USER_DISABLED);
        }
        if (request.nickname() != null) customer.setNickname(request.nickname());
        if (request.avatar() != null) customer.setAvatar(request.avatar());
        if (request.email() != null) customer.setEmail(request.email());
        if (request.gender() != null) customer.setGender(request.gender());
        if (request.birthday() != null) customer.setBirthday(request.birthday());
        userRepository.updateCustomerProfile(customer);
    }

    /**
     * 修改密码。
     * 管理员必须校验原密码；消费者已有密码时必须校验，短信登录用户（password 为 null）首次设置密码可跳过校验。
     */
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(ChangePasswordRequest request) {
        if (USER_TYPE_ADMIN.equals(request.userType())) {
            AdminUserPO admin = userRepository.findAdminForLoginById(request.userId());
            if (admin == null) {
                throw new BizException(UserErrorCode.USER_NOT_FOUND);
            }
            if (admin.getStatus() == 0) {
                throw new BizException(UserErrorCode.USER_DISABLED);
            }
            if (request.oldPassword() == null
                    || !passwordEncoder.matches(request.oldPassword(), admin.getPassword())) {
                throw new BizException(UserErrorCode.OLD_PASSWORD_ERROR);
            }
            admin.setPassword(passwordEncoder.encode(request.newPassword()));
            userRepository.updateAdminProfile(admin);
            return;
        }

        CustomerPO customer = userRepository.findCustomerById(request.userId())
                .orElseThrow(() -> new BizException(UserErrorCode.CUSTOMER_NOT_FOUND));
        if (customer.getStatus() == 0) {
            throw new BizException(UserErrorCode.USER_DISABLED);
        }
        // C 端：已有密码必须校验原密码；从未设置密码的短信用户允许首次设置
        if (customer.getPassword() != null) {
            if (request.oldPassword() == null
                    || !passwordEncoder.matches(request.oldPassword(), customer.getPassword())) {
                throw new BizException(UserErrorCode.OLD_PASSWORD_ERROR);
            }
        }
        userRepository.updateCustomerPassword(
                customer.getId(), passwordEncoder.encode(request.newPassword()));
    }

    /**
     * 绑定第三方登录。同一 open_id 已被其他消费者绑定则拒绝; 同一消费者同一 provider 已绑定则拒绝。
     */
    public void bindSocial(BindSocialRequest request) {
        CustomerPO customer = userRepository.findCustomerById(request.customerId())
                .orElseThrow(() -> new BizException(UserErrorCode.CUSTOMER_NOT_FOUND));

        userRepository.findSocial(request.customerId(), request.provider())
                .ifPresent(s -> {
                    throw new BizException(UserErrorCode.SOCIAL_ALREADY_BOUND);
                });

        userRepository.findSocialByOpenId(request.provider(), request.openId())
                .ifPresent(existing -> {
                    if (!existing.getCustomerId().equals(request.customerId())) {
                        throw new BizException(UserErrorCode.SOCIAL_ALREADY_BOUND);
                    }
                });

        CustomerSocialPO social = new CustomerSocialPO();
        social.setId(idGen.nextId());
        social.setCustomerId(request.customerId());
        social.setProvider(request.provider());
        social.setOpenId(request.openId());
        social.setUnionId(request.unionId());
        social.setNickname(request.nickname());
        social.setAvatar(request.avatar());
        social.setCreatedAt(LocalDateTime.now());
        social.setUpdatedAt(LocalDateTime.now());
        userRepository.saveSocial(social);
        log.info("social bound, customerId={}, provider={}",
                customer.getId(), request.provider());
    }

    /**
     * 解绑第三方登录。未绑定时抛 SOCIAL_NOT_BOUND。
     */
    public void unbindSocial(UnbindSocialRequest request) {
        userRepository.findSocial(request.customerId(), request.provider())
                .orElseThrow(() -> new BizException(UserErrorCode.SOCIAL_NOT_BOUND));
        userRepository.deleteSocial(request.customerId(), request.provider());
    }
}
