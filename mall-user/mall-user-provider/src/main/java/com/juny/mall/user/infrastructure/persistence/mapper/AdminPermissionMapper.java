package com.juny.mall.user.infrastructure.persistence.mapper;


import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * Created by jun.Y on 2026/12/16
 */
@Mapper
public interface AdminPermissionMapper {

    @Select("""
            SELECT DISTINCT p.permission_code
            FROM t_admin_user_role ur
            JOIN t_admin_role r ON r.id = ur.role_id
                AND r.status = 1 AND r.deleted = 0
            JOIN t_admin_role_permission rp ON rp.role_id = r.id
            JOIN t_admin_permission p ON p.id = rp.permission_id
                AND p.status = 1
            WHERE ur.admin_id = #{adminId}
            ORDER BY p.permission_code
            """)
    List<String> selectPermissionCodesByAdminId(@Param("adminId") Long adminId);
}
