package com.juny.mall.product.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 规格模板聚合主表 PO（乐观锁载体）。
 * <p>version 不用@Version 注解——由 Repository 手动 CAS 精细控制</p>
 * （新建 insert version=0、更新 WHERE version=?）
 * <p>
 * Created by jun.Y on 2026/12/31
 */
@Data
@TableName("t_spec_template")
public class SpecTemplatePO {
    @TableId(type = IdType.ASSIGN_ID)
    private Long categoryId;
    @Version
    private Integer version;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
