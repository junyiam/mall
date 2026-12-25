package com.juny.mall.order.provider.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.juny.mall.order.provider.infrastructure.persistence.po.OrderFlowPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 *
 * Created by jun.Y on 2026/12/25
 */
@Mapper
public interface OrderFlowMapper extends BaseMapper<OrderFlowPO> {

    /**
     * 幂等判断：同一订单某类操作是否执行过（幂等键为 null 时不参与）
     */
    @Select("""
            SELECT COUNT(1) FROM t_order_flow
            WHERE order_id = #{orderId}
              AND operation_type = #{operationType} 
            """)
    long countByOrderAndOperation(@Param("orderId") Long orderId,
                                  @Param("operationType") String operationType);

    /**
     * 按幂等键查流水：并发幂等兜底的读检查
     */
    @Select("""
            SELECT id, order_id, order_no, operation_type, from_status,
                   to_status, idempotency_key, operator_id, reason,
                   trace_id, created_at
            FROM t_order_flow
            WHERE order_id = #{orderId}
              AND operation_type = #{operationType}
              AND idempotency_key = #{idempotencyKey}
            LIMIT 1         
            """)
    OrderFlowPO selectByIdempotencyKey(@Param("orderId") Long orderId,
                                       @Param("operationType") String operationType,
                                       @Param("idempotencyKey") String idempotencyKey);
}
