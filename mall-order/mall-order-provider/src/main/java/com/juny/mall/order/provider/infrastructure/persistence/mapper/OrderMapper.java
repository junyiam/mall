package com.juny.mall.order.provider.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.juny.mall.order.provider.infrastructure.persistence.po.OrderPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 *
 * Created by jun.Y on 2026/12/23
 */
@Mapper
public interface OrderMapper extends BaseMapper<OrderPO> {

    @Select("""
            SELECT id, order_no, user_id, idempotency_key, status,
                   total_amount, discount_amount, freight_amount, pay_amount,
                   receiver_name, receiver_phone, receiver_province, receiver_city,
                   receiver_district, receiver_detail, remark,
                   pay_deadline, paid_at, cancelled_at, cancel_reason, finished_at,
                   version, created_at, updated_at
            FROM t_order
            WHERE id = #{id} AND deleted = 0
            """)
    OrderPO selectByIdNoDeleted(@Param("id") Long id);

    @Select("""
            SELECT id, order_no, user_id, idempotency_key, status,
                   total_amount, discount_amount, freight_amount, pay_amount,
                   version, created_at
            FROM t_order
            WHERE user_id = #{userId} AND idempotency_key = #{idempotencyKey}
              AND deleted = 0
            LIMIT 1
            """)
    OrderPO selectByIdempotencyKey(@Param("userId") Long userId,
                                   @Param("idempotencyKey") String idempotencyKey);
}
