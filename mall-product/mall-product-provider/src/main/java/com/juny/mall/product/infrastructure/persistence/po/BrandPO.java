package com.juny.mall.product.infrastructure.persistence.po;


import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@Data
@TableName("t_brand")
public class BrandPO {
    @TableId
    private Long id;
    private String brandName;
    private String logo;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
