package com.juny.mall.user.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.juny.mall.user.infrastructure.persistence.po.AdminUserPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
@Mapper
public interface AdminUserMapper extends BaseMapper<AdminUserPO> {

    @Select("""
            SELECT id, username, password, status,
                   failed_count, locked_until, version
            FROM t_admin_user
            WHERE username = #{username} AND deleted = 0
            LIMIT 1
            """)
    AdminUserPO selectForLogin(@Param("username") String username);

    @Select("""
            SELECT id, username, real_name, phone, email, status,
                   last_login_at, last_login_ip, created_at
            FROM t_admin_user
            WHERE id = #{id} AND deleted = 0
            """)
    AdminUserPO selectDetailById(@Param("id") Long id);
}
