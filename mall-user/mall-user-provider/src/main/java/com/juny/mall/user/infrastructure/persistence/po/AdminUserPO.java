package com.juny.mall.user.infrastructure.persistence.po;


import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Created by jun.Y on 2026/12/15
 */
@Data
@TableName("t_admin_user")
public class AdminUserPO {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String username;
    private String password;
    private String realName;
    private String employeeNo;
    private String department;
    private String phone;
    private String email;
    private Integer status;
    private Integer failedCount;
    private LocalDateTime lockedUntil;
    private LocalDateTime lastLoginAt;
    private String lastLoginIp;
    @Version
    private Integer version;
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}