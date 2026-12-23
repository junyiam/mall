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
@TableName("t_category")
public class CategoryPO {
    @TableId
    private Long id;
    private Long parentId;
    private String name;
    private Integer level;
    private String path;
    private String icon;
    private Integer sort;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
