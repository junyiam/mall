package com.juny.mall.user.infrastructure.persistence.po;


import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
@Data
@TableName("t_customer_address")
public class CustomerAddressPO {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long customerId;
    private String receiverName;
    private String receiverPhone;
    private String province;
    private String city;
    private String district;
    private String detail;
    private String postalCode;
    private String tag;
    private Integer isDefault;
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}