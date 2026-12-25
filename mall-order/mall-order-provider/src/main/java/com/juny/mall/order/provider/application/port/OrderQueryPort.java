package com.juny.mall.order.provider.application.port;


import com.juny.mall.order.api.dto.response.OrderPageResponse;

/**
 * 订单读模型查询端口。
 *
 * <b>读模型与 Repository 的区别</b>：
 * <ul>
 *     <li>{@code OrderRepository} —— 聚合根的持久化，用于写路径，返回 {@code Order} 聚合根（含明细）</li>
 *     <li>{@code OrderQueryPort} —— 读模型查询，用于读路径，返回 {@code orderPageResponse} (列表 DTO,不含明细)</li>
 * </ul>
 * <b>为什么读模型不走 Repository</b>：分页列表只需要 {@code t_order} 主表的
 * 列表字段，不需要加载 {@code t_order item} 明细——走 Repository 值域完整聚合根，产生 N+1 查询。
 * <b>为什么用 Port 而不是直接注入 Mapper</b>:
 * <ul>
 *     <li>应用层不依赖 {@code IPage}、{@code OrderPO} 等 infrastructure 类型</li>
 *     <li>未来读模型从 MySQL 切换到 ES/CliHouse 时，只换实现类，应用层不动</li>
 *     <li>单元测试 mock 端口接口，不需要启动 MyBatis-Plus 上下文</li>
 * </ul>
 * <p>
 * Created by jun.Y on 2026/12/26
 */
public interface OrderQueryPort {

    /**
     * 分页查询用户订单列表。
     */
    OrderPageResponse listOrders(Long userId, String status,
                                 int pageNum, int pageSize);
}
