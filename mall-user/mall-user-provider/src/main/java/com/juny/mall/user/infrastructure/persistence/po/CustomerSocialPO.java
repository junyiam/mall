package com.juny.mall.user.infrastructure.persistence.po;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
@Data
@TableName("t_customer_social")
public class CustomerSocialPO {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long customerId;
    private String provider;
    private String openId;
    private String unionId;
    private String nickname;
    private String avatar;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
