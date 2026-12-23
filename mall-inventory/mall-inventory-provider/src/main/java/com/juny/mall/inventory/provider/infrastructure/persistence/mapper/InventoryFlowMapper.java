package com.juny.mall.inventory.provider.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.juny.mall.inventory.provider.infrastructure.persistence.po.InventoryFlowPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Mapper
public interface InventoryFlowMapper extends BaseMapper<InventoryFlowPO> {

    /**
     * 幂等判断：同一订单对同一 SKU 的某类操作是否已执行过。
     * 用于 LOCK / RELEASE / CONFIRM 的幂等检查。
     * <p>
     * 走 {@code idx_order_id(order_id)} 索引。查询条件为
     * {@code order_id + sku_id + operation_type}，三个列的组合选择性高，
     * 但索引只有 {@code order_id}——一个订单通常只有几个 SKU，
     * 扫描行数有限（10 行以内），走 {@code idx_order_id} 足够。
     * <p>
     * 返回 {@code > 0} 表示已执行过，调用方应返回幂等结果而不是重复扣减。
     * <p>
     * <b>并发窗口</b>：读检查与后续 insert 之间存在窗口——两个并发请求
     * 同时通过检查（都返回 0），都会执行扣减和 insert。当前依靠
     * {@code SELECT FOR UPDATE} 行锁串行化同一 SKU 的操作，
     * 使两个并发请求不会同时通过检查。数据库层最终兜底依赖
     * 建议补建的 {@code uk_order_sku_operation} 唯一索引。
     */
    @Select("""
            SELECT COUNT(1) FROM t_inventory_flow
            WHERE order_id = #{orderId}
              AND sku_id = #{skuId}
              AND operation_type = #{operationType}
            """)
    long countByOrderAndOperation(@Param("orderId") Long orderId,
                                  @Param("skuId") Long skuId,
                                  @Param("operationType") String operationType);
    /**
     * 在持有库存行锁后做当前读，确认同一订单、库存记录和操作类型是否已执行。
     * FOR UPDATE 避免可重复读快照看不到并发事务刚提交的流水。
     */
    @Select("""
            SELECT id FROM t_inventory_flow
            WHERE order_id = #{orderId} AND inventory_id = #{inventoryId}
              AND operation_type = #{operationType}
            LIMIT 1 FOR UPDATE
            """)
    Long selectOrderOperationIdForUpdate(@Param("orderId") Long orderId,
                                         @Param("inventoryId") Long inventoryId,
                                         @Param("operationType") String operationType);

    /**
     * 按幂等键查询流水，用于手动调整和指更新的快速幂等判断。
     * 走 uk_idempotency_key 唯一索引，返回 null 表示首次执行
     *
     */
    @Select("""
            SELECT id, inventory_id, sku_id, operation_type, quantity,
                   order_id, reason, operator_id, idempotency_key,
                   trace_id, created_at
            FROM t_inventory_flow
            WHERE idempotency_key = #{idempotencyKey}
            """)
    InventoryFlowPO selectByIdempotencyKey(@Param("idempotencyKey") String idempotencyKey);

    /**
     * 分页查询流水：显示列， 不 SELECT *。
     * 走 idx_sku_time(sku_id, created_at DESC) 索引。
     */
    @Select("""
            SELECT id, inventory_id, sku_id, operation_type, quantity,
                   order_id, trace_id, created_at
            FROM t_inventory_flow
            WHERE sku_id = #{skuId}
            ORDER BY created_at DESC
            """)
    IPage<InventoryFlowPO> selectFlowPage(IPage<InventoryFlowPO> page,
                                          @Param("skuId") Long skuId);
}
