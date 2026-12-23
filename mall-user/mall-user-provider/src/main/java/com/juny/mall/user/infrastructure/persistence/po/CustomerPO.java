package com.juny.mall.user.infrastructure.persistence.po;


import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
@Data
@TableName("t_customer")
public class CustomerPO {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String customerNo;
    private String phone;
    private String email;
    private String password;
    private String nickname;
    private String avatar;
    private Integer gender;
    private LocalDate birthday;
    private Integer status;
    private String registerSource;
    private String registerIp;
    private LocalDateTime lastLoginAt;
    private String lastLoginIp;
    @Version
    private Integer version;
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}