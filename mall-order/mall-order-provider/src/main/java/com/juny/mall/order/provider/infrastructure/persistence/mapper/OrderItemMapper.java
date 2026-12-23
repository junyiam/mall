package com.juny.mall.order.provider.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.juny.mall.order.provider.infrastructure.persistence.po.OrderItemPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/23
 */
@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItemPO> {

    @Select("""
            SELECT id, order_id, order_no, user_id, sku_id, sku_name,
                   sku_image, sku_attributes, unit_price, quantity, subtotal
            FROM t_order_item
            WHERE order_id = #{orderId}
            ORDER BY id
            """)
    List<OrderItemPO> selectByOrderId(@Param("orderId") Long orderId);
}
