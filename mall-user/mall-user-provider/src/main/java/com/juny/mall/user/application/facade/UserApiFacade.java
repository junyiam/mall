package com.juny.mall.user.application.facade;


import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.user.api.UserApi;
import com.juny.mall.user.api.dto.request.*;
import com.juny.mall.user.api.dto.response.*;
import com.juny.mall.user.application.service.UserProfileAppService;
import com.juny.mall.user.exception.UserErrorCode;
import com.juny.mall.user.infrastructure.persistence.po.AdminUserPO;
import com.juny.mall.user.infrastructure.persistence.po.CustomerAddressPO;
import com.juny.mall.user.infrastructure.persistence.po.CustomerPO;
import com.juny.mall.user.repository.UserRepository;
import com.juny.mall.user.service.AddressAppService;
import com.juny.mall.user.service.AdminPermissionQueryService;
import com.juny.mall.user.service.LoginUserQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;
import org.apache.dubbo.config.annotation.Method;
import org.slf4j.MDC;

import java.util.function.Supplier;

/**
 * 用户中心 Dubbo 门面实现。
 * 职责：协议适配（Request -> 内部调用 -> Response），不承载业务规则。
 * 业务规则在 LoginUserQueryService / UserProfileAppService / AddressAppService 中。
 * Created by jun.Y on 2026/12/15
 */
// 类级默认：1000ms、不重试（retries=0 在 failover 下同样只发起一次调用，
// 与 failfast 等效；消费方仍可用 @DubboReference 显式指定 cluster）。
// @Method 不支持 cluster 属性，故不在类级强制 cluster=failfast，
// 以保证两个查询方法的 retries=1 在默认 failover 下真正生效。
@DubboService(
        version = "1.0.0",
        timeout = 1000,
        retries = 0,
        methods = {
                // 读操作幂等，允许一次重试（超时沿用类级 1000ms）
                @Method(name = "getUser", retries = 1),
                @Method(name = "listAddresses", retries = 1),
                // 写操作放宽到 2000ms，仍不重试
                @Method(name = "updateProfile", timeout = 2000),
                @Method(name = "changePassword", timeout = 2000),
                @Method(name = "bindSocial", timeout = 2000),
                @Method(name = "unbindSocial", timeout = 2000),
                @Method(name = "addAddress", timeout = 2000),
                @Method(name = "deleteAddress", timeout = 2000)
        }
)
@RequiredArgsConstructor
@Slf4j
public class UserApiFacade implements UserApi {

    private final LoginUserQueryService loginUserQueryService;
    private final UserProfileAppService userProfileAppService;
    private final AddressAppService addressAppService;
    private final UserRepository userRepository;
    private final AdminPermissionQueryService adminPermissionQueryService;

    // ==================== 登录相关 ====================

    @Override
    public LoginUserResponse getUserForLogin(GetLoginUserRequest request) {
        requireRequest(request, "getUserForLogin");
        return execute("getUserForLogin", request.username(),
                () -> toLoginUserResponse(
                        loginUserQueryService.getAdminForLogin(request.username())));
    }

    @Override
    public void recordLoginFailure(RecordLoginFailureRequest request) {
        requireRequest(request, "recordLoginFailure");
        execute("recordLoginFailure", request.userId(), () -> {
            loginUserQueryService.recordLoginFailure(request.userId());
            return null;
        });
    }

    @Override
    public void recordLoginSuccess(RecordLoginSuccessRequest request) {
        requireRequest(request, "recordLoginSuccess");
        execute("recordLoginSuccess", request.userId(), () -> {
            loginUserQueryService.recordLoginSuccess(request.userId(), request.clientIp());
            return null;
        });
    }

    @Override
    public AdminPermissionResponse getAdminPermissions(GetAdminPermissionRequest request) {
        requireRequest(request, "getAdminPermissions");
        return execute("getAdminPermissions", request.adminId(),
                () -> new AdminPermissionResponse(
                        adminPermissionQueryService.listPermissions(request.adminId())));
    }

    // ==================== 用户资料 ====================

    @Override
    public UserDetailResponse getUser(GetUserRequest request) {
        requireRequest(request, "getUser");
        if (AuthConstants.USER_TYPE_ADMIN.equals(request.userType())) {
            AdminUserPO admin = userRepository.findAdminById(request.userId())
                    .orElse(null);
            return admin == null ? null : toAdminDetail(admin);

        }
        if (AuthConstants.USER_TYPE_CUSTOMER.equals(request.userType())) {
            CustomerPO customer = userRepository.findCustomerById(request.userId())
                    .orElse(null);
            return customer == null ? null : toCustomerDetail(customer);
        }

        // 未知 userType: 参数错误，不落入默认分支
        throw new BizException(UserErrorCode.USER_PARAM_INVALID);
    }

    @Override
    public void updateProfile(UpdateProfileRequest request) {
        requireRequest(request, "updateProfile");
        execute("updateProfile", request.userId(), () -> {
            userProfileAppService.updateProfile(request);
            return null;
        });
    }

    @Override
    public void changePassword(ChangePasswordRequest request) {
        requireRequest(request, "changePassword");
        execute("changePassword", request.userId(), () -> {
            userProfileAppService.changePassword(request);
            return null;
        });
    }

    // ==================== 社交绑定 ====================

    @Override
    public void bindSocial(BindSocialRequest request) {
        requireRequest(request, "bindSocial");
        execute("bindSocial", request.customerId(), () -> {
            userProfileAppService.bindSocial(request);
            return null;
        });
    }

    @Override
    public void unbindSocial(UnbindSocialRequest request) {
        requireRequest(request, "unbindSocial");
        execute("unbindSocial", request.customerId(), () -> {
            userProfileAppService.unbindSocial(request);
            return null;
        });
    }

    // ==================== 收货地址 ====================

    @Override
    public AddressPageResponse listAddresses(ListAddressRequest request) {
        requireRequest(request, "listAddresses");
        return execute("listAddresses", request.customerId(),
                () -> addressAppService.listAddresses(request));
    }

    @Override
    public AddressResponse addAddress(AddAddressRequest request) {
        requireRequest(request, "addAddress");
        return execute("addAddress", request.customerId(),
                () -> addressAppService.addAddress(request));
    }

    @Override
    public void deleteAddress(DeleteAddressRequest request) {
        requireRequest(request, "deleteAddress");
        execute("deleteAddress", request.customerId(), () -> {
            addressAppService.deleteAddress(request);
            return null;
        });
    }

    /**
     * 查询单个收货地址（订单服务下单时读取地址快照）。
     * 地址不存在或不属于该消费者时返回 null，不抛异常——
     * 由订单服务抛自己的 ADDRESS_INVALID（203004）。
     */
    @Override
    public UserAddressResponse getUserAddress(GetUserAddressRequest request) {
        requireRequest(request, "getUserAddress");
        return execute("getUserAddress", request.customerId(), () -> {
            AddressResponse address = addressAppService.getAddress(
                    request.customerId(), request.addressId());
            if (address == null) {
                return null;
            }
            return new UserAddressResponse(
                    address.addressId(), address.receiverName(),
                    address.receiverPhone(), address.province(),
                    address.city(), address.district(), address.detail());
        });
    }

    /**
     * 统一执行模板。
     * - BizException / SystemException：已携带错误码，直接透传，由 ErrorCodeFilter 写入 Dubbo attachment
     * - IllegalArgumentException：值对象翻译失败，翻译为 USER_PARAM_INVALID
     * - 其他 Exception：未预期，停留原始异常链，翻译为 USER_DB_ERROR
     */
    private <T> T execute(String operation, Object bizKey, Supplier<T> action) {
        try {
            return action.get();
        } catch (BizException | SystemException e) {
            throw e;
        } catch (IllegalArgumentException e) {
            log.warn("illegal argument in {}, bizKey={}, msg={}",
                    operation, bizKey, e.getMessage());
            throw new BizException(UserErrorCode.USER_PARAM_INVALID);
        } catch (Exception e) {
            log.error("unexpected exception in {}, bizKey={}, traceId={}",
                    operation, bizKey, MDC.get(AuthConstants.MDC_TRACE_ID), e);
            throw new SystemException(UserErrorCode.USER_DB_ERROR, e);
        }
    }

    /**
     * 入口判空：null request 是调用方的严重错误，直接抛参数错误
     */
    private void requireRequest(Object request, String operation) {
        if (request == null) {
            log.warn("null request in {}", operation);
            throw new BizException(UserErrorCode.USER_PARAM_INVALID);
        }
    }

    // ==================== 领域对象 → 响应 DTO 转换 ====================

    /**
     * 用户不存在返回 null 由 mall-auth 统一处理为 LOGIN_FAILED，防用户枚举。
     * password 字段是 BCcrypt 哈希，仅在内网 Dubbo 调用中传输， mall-auth 侧用完即弃。
     */
    private LoginUserResponse toLoginUserResponse(AdminUserPO admin) {
        if (admin == null) {
            return null;
        }
        return new LoginUserResponse(
                admin.getId(),
                admin.getUsername(),
                admin.getPassword(),
                admin.getStatus(),
                admin.getFailedCount(),
                admin.getLockedUntil());
    }

    private UserDetailResponse toAdminDetail(AdminUserPO admin) {
        return new UserDetailResponse(
                admin.getId(),
                admin.getUsername(),
                admin.getRealName(),
                null,       // 管理员无昵称字段
                admin.getPhone(),
                admin.getEmail(),
                null,         // 管理员无头像字段
                admin.getStatus(),
                admin.getLastLoginAt(),
                admin.getLastLoginIp(),
                admin.getCreatedAt());
    }

    /**
     * 消费者 PO → 用户详情响应。
     * 字段取舍：
     * - username 用 phone 填充，C 端消费者的登录标识是手机号
     * - realName 填 null，消费者没有真实姓名字段
     * - 不暴露 password、failedCount、lockedUntil、registerIp、version 等内部字段
     */
    private UserDetailResponse toCustomerDetail(CustomerPO customer) {
        return new UserDetailResponse(
                customer.getId(),          // userId
                customer.getPhone(),       // username：C 端用手机号作为用户名
                null,                      // realName：消费者无真实姓名
                customer.getNickname(),    // nickname
                customer.getPhone(),       // phone
                customer.getEmail(),       // email
                customer.getAvatar(),      // avatar
                customer.getStatus(),      // status
                customer.getLastLoginAt(), // lastLoginAt
                customer.getLastLoginIp(), // lastLoginIp
                customer.getCreatedAt()    // createdAt
        );
    }
}
