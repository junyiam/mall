package com.juny.mall.product.infrastructure.persistence.po;


import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@Data
@TableName("t_product")
public class ProductPO {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String productNo;
    private String productName;
    /** 商品主图 URL，落库 t_product.main_image */
    private String mainImage;
    private Long categoryId;
    private String categoryPath;
    private String brandName;
    private String status;
    private Integer sortWeight;
    @Version
    private Integer version;
    @TableLogic
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
