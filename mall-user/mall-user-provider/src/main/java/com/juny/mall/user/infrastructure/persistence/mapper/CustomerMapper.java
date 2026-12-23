package com.juny.mall.user.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.juny.mall.user.infrastructure.persistence.po.CustomerPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
@Mapper
public interface CustomerMapper extends BaseMapper<CustomerPO> {

    @Select("""
            SELECT id, nickname, phone, email, status,
                   last_login_at, last_login_ip, created_at
            FROM t_customer
            WHERE id = #{id} AND deleted = 0
            """)
    CustomerPO selectDetailById(@Param("id") Long id);

    /** C 端手机号登录预留：只取登录必需列 */
    @Select("""
            SELECT id, phone, password, status, version
            FROM t_customer
            WHERE phone = #{phone} AND deleted = 0
            LIMIT 1
            """)
    CustomerPO selectForLoginByPhone(@Param("phone") String phone);
}
