package com.juny.mall.product.infrastructure.persistence.po;


import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 规格参数 PO。 子表无 version。
 * <p>
 * Created by jun.Y on 2026/12/27
 */
@Data
@TableName("t_spec_param")
public class SpecParamPO {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long groupId;
    private Long categoryId;
    private String paramName;
    private Integer isSpec;
    private Integer isRequired;
    private Integer isSearchable;
    private String valueType;
    private String options;
    /**
     * 越大越靠前
     */
    private Integer sort;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
