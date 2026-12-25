package com.juny.mall.user.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.juny.mall.user.infrastructure.persistence.po.CustomerAddressPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
@Mapper
public interface CustomerAddressMapper extends BaseMapper<CustomerAddressPO> {

    /**
     * 查地址列表：默认地址优先，走 idx_customer_default 覆盖索引
     */
    @Select("""
            SELECT id, customer_id, receiver_name, receiver_phone,
                   province, city, district, detail, tag, is_default, created_at
            FROM t_customer_address
            WHERE customer_id = #{customerId} AND deleted = 0
            ORDER BY is_default DESC, created_at DESC
            """)
    List<CustomerAddressPO> selectByCustomerId(@Param("customerId") Long customerId);

    @Select("""
        SELECT id, customer_id, receiver_name, receiver_phone,
               province, city, district, detail, postal_code, tag,
               is_default, created_at
        FROM t_customer_address
        WHERE id = #{addressId} AND customer_id = #{customerId} AND deleted = 0
        LIMIT 1
        """)
    CustomerAddressPO selectByIdAndCustomerId(@Param("customerId") Long customerId,
                                              @Param("addressId") Long addressId);
}
