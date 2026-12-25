package com.juny.mall.order.provider.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.juny.mall.order.provider.infrastructure.persistence.po.OrderPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 订单读模型 Mapper。
 * <p>
 * 分页查询走 {@code idx_user_status_created(user_id, status,created_at DESC)} 索引。
 * 不带 status 时走 {@code idx_user_created(user_id, created_at DESC)}。
 * 显示列，不 SELECT *。
 * <p>
 * Created by jun.Y on 2026/12/25
 */
@Mapper
public interface OrderQueryMapper extends BaseMapper<OrderPO> {

    /**
     * 分页查询用户订单。
     * status 为 null 时不按状态过滤。
     * 显示列：分页列表不需要 receiver_* 等 展示字段，避免宽表 IO。
     */
    @Select("""
            <script>
            SELECT id, order_no, user_id, status,
                   total_amount, discount_amount, freight_amount, pay_amount,
                   pay_deadline, paid_at, cancelled_at, created_at
            FROM t_order
            WHERE user_id = #{userId} AND deleted = 0
            <if test="status != null and status != ''">
                AND status = #{status}
            </if>           
            </script>
            """)
    IPage<OrderPO> selectPage(IPage<OrderPO> page,
                              @Param("userId") Long userId,
                              @Param("status") String status);
}
