package com.juny.mall.user.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.juny.mall.user.infrastructure.persistence.po.CustomerSocialPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
@Mapper
public interface CustomerSocialMapper extends BaseMapper<CustomerSocialPO> {

    @Select("""
            SELECT id, customer_id, provider, open_id, union_id, nickname, avatar,
                   created_at, updated_at
            FROM t_customer_social
            WHERE customer_id = #{customerId} AND provider = #{provider}
            LIMIT 1
            """)
    CustomerSocialPO selectByCustomerAndProvider(
            @Param("customerId") Long customerId,
            @Param("provider") String provider);

    @Select("""
            SELECT id, customer_id, provider, open_id, union_id, nickname, avatar
            FROM t_customer_social
            WHERE provider = #{provider} AND open_id = #{openId}
            LIMIT 1
            """)
    CustomerSocialPO selectByProviderAndOpenId(
            @Param("provider") String provider,
            @Param("openId") String openId);
}
