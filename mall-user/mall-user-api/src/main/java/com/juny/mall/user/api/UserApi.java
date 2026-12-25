package com.juny.mall.user.api;

import com.juny.mall.user.api.dto.request.*;
import com.juny.mall.user.api.dto.response.*;

/**
 * 用户中心 Dubbo 契约。
 *
 * <p><b>定位</b>：供 {@code mall-auth}（登录校验、登录状态回写）、
 * {@code mall-bff-admin}（管理员资料查询）、未来的 {@code mall-bff-customer}
 * （消费者资料、收货地址、社交绑定）调用。
 *
 * <p><b>异常约定</b>：本接口不抛业务异常。查询类方法在数据不存在时返回 {@code null}
 * 或空集合，由调用方按业务语义决定映射为哪个错误码。写操作在数据不存在或状态不允许时
 * 抛 {@code BizException}，由 {@code mall-comm} 的 {@code ErrorCodeFilter} 写入
 * Dubbo attachment 透传错误码。
 *
 * <p><b>版本策略</b>：接口不兼容变更时递增 {@code version}。当前为 1.0.0。
 *
 * <p><b>治理参数</b>：timeout/retries 等方法级配置统一声明在实现类
 * {@code UserApiFacade} 的 {@code @DubboService(methods = @Method(...))} 上。
 * 接口方法上不放 Dubbo 注解——{@code @DubboService} 只在实现类上被 Dubbo 扫描，
 * 标注在接口方法上的同名注解不会生效。
 */
public interface UserApi {

    // ==================== 登录校验 ====================

    /**
     * 登录用：返回认证所需的最小数据集。
     *
     * <p>只返回 {@code userId}、{@code username}、{@code password}（BCrypt 哈希）、
     * {@code status}、{@code failedCount}、{@code lockedUntil} 六列，
     * 不查 {@code real_name}、{@code email} 等展示字段。
     *
     * <p><b>用户不存在返回 {@code null}，不抛异常</b>——由 {@code mall-auth} 统一
     * 处理为 {@code LOGIN_FAILED}，防止通过错误码枚举有效用户名。
     *
     * <p>超时 1000ms、不重试：登录是用户等待的关键路径，应快速失败；
     * 重试会在失败时放大认证服务的延迟。
     */
    LoginUserResponse getUserForLogin(GetLoginUserRequest request);

    /**
     * 登录失败：累加失败次数，达到阈值（5 次）自动锁定 15 分钟。
     *
     * <p>锁定后 {@code failedCount} 重置为 0，避免锁定解除后第一次失败就再次锁定。
     * 用户不存在时静默忽略，不抛异常——登录失败的幂等回写不应因用户不存在而报错。
     *
     * <p>写操作不重试：重复回写会多算失败次数，导致提前锁定。
     */
    void recordLoginFailure(RecordLoginFailureRequest request);

    /**
     * 登录成功：重置失败次数与锁定状态，更新最后登录时间与 IP。
     *
     * <p>用户不存在时静默忽略。
     *
     * <p>写操作不重试：重复回写会重复更新最后登录时间，但不会造成状态错误。
     */
    void recordLoginSuccess(RecordLoginSuccessRequest request);

    /**
     * 查询管理员权限点集合
     * <p>
     * 通过 RBAC 四表 JOIN 查询：{@code t_admin_user_role -> t_admin_role ->
     *     t_admin_role_permission -> t_admin_permission}。
     * <p>
     * 管理员不存在或没有任何角色时，返回空列表，不抛异常。
     * <p>
     * 查询操作允许一次重试：读操作幂等，重试可提高可用性。
     * */
     AdminPermissionResponse getAdminPermissions(GetAdminPermissionRequest request);


    // ==================== 用户资料 ====================

    /**
     * 查询用户资料。
     *
     * <p>按 {@code userType} 区分主体：{@code ADMIN} 查 {@code t_admin_user}，
     * {@code CUSTOMER} 查 {@code t_customer}。未知 {@code userType}（含 {@code null}）
     * 抛 {@code BizException(USER_PARAM_INVALID)}，不落入默认分支。
     *
     * <p>用户不存在返回 {@code null}，不抛异常。
     *
     * <p>查询操作允许一次重试：读操作幂等，重试可提高可用性。
     */
    UserDetailResponse getUser(GetUserRequest request);

    /**
     * 修改用户资料。只更新非 {@code null} 字段。
     *
     * <p>管理员可改 {@code realName}（由 {@code nickname} 传入）、{@code email}；
     * 消费者可改 {@code nickname}、{@code avatar}、{@code email}、{@code gender}、
     * {@code birthday}。
     *
     * <p>用户不存在抛 {@code BizException(USER_NOT_FOUND)}；
     * 账号禁用抛 {@code BizException(USER_DISABLED)}。
     */
    void updateProfile(UpdateProfileRequest request);

    /**
     * 修改密码。
     *
     * <p>管理员必须校验原密码；消费者已有密码时必须校验，短信登录用户
     * （{@code password} 为 {@code null}）首次设置密码时 {@code oldPassword}
     * 可传 {@code null} 跳过校验。
     *
     * <p>原密码错误抛 {@code BizException(OLD_PASSWORD_ERROR)}；
     * 用户不存在抛 {@code BizException(USER_NOT_FOUND)}。
     */
    void changePassword(ChangePasswordRequest request);

    // ==================== 社交绑定 ====================

    /**
     * 绑定第三方登录。
     *
     * <p>同一消费者同一 {@code provider} 已绑定，或同一 {@code open_id} 已被其他
     * 消费者绑定，均抛 {@code BizException(SOCIAL_ALREADY_BOUND)}。
     * 消费者不存在抛 {@code BizException(CUSTOMER_NOT_FOUND)}。
     */
    void bindSocial(BindSocialRequest request);

    /**
     * 解绑第三方登录。未绑定时抛 {@code BizException(SOCIAL_NOT_BOUND)}。
     */
    void unbindSocial(UnbindSocialRequest request);

    // ==================== 收货地址 ====================

    /**
     * 查询消费者收货地址列表。默认地址排在首位，按创建时间倒序。
     *
     * <p>消费者不存在返回空列表，不抛异常——地址列表查询不应因消费者不存在而失败。
     *
     * <p>查询操作允许一次重试。
     */
    AddressPageResponse listAddresses(ListAddressRequest request);

    /**
     * 新增收货地址。
     *
     * <p>地址数量达到上限（20 条）抛 {@code BizException(ADDRESS_LIMIT_EXCEEDED)}。
     * 设为默认地址或第一条地址时，自动清除该用户的其他默认地址。
     */
    AddressResponse addAddress(AddAddressRequest request);

    /**
     * 删除收货地址。地址不存在或不属于该消费者时，删除影响行数为 0，静默成功
     * （幂等删除）。
     */
    void deleteAddress(DeleteAddressRequest request);

    UserAddressResponse getUserAddress(GetUserAddressRequest request);
}
