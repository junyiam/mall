package com.juny.mall.product.infrastructure.persistence.po;


import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@Data
@TableName("t_sku")
public class SkuPO {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long productId;
    private String skuCode;
    private String skuName;
    private BigDecimal price;
    private BigDecimal marketPrice;
    private BigDecimal costPrice;
    private Integer stock;
    private String skuImage;
    private String attributes;
    private String status;
    @Version
    private Integer version;
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
