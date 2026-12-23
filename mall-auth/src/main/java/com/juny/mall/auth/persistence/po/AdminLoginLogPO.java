package com.juny.mall.auth.persistence.po;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/13
 */
@Data
@TableName("t_admin_login_log")
public class AdminLoginLogPO {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long adminId;
    private String username;
    private Integer success;
    private String failReason;
    private String clientIp;
    private String userAgent;
    private String traceId;
    private LocalDateTime createdAt;
}
