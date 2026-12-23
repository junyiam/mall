package com.juny.mall.auth.persistence.mapper;


import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/13
 */
@Mapper
public interface AdminPermissionMapper {

    @Select("""
            SELECT DISTINCT p.permission_code
            FROM t_admin_user_role ur
            JOIN t_admin_role_permission rp ON rp.role_id = ur.role_id
            JOIN t_admin_permission p ON p.id = rp.permission_id
            WHERE ur.admin_id = #{adminId} AND p.status = 1
            """)
    List<String> selectPermissionsByAdminId(@Param("adminId") Long adminId);
}
