package com.juny.mall.product.infrastructure.persistence.po;


import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 规格组 PO。子表无 version（乐观锁在主表）。
 * <p>
 * Created by jun.Y on 2026/12/28
 */
@Data
@TableName("t_spec_group")
public class SpecGroupPO {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long categoryId;
    private String groupName;
    private Integer sort;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
