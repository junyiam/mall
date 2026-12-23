package com.juny.mall.inventory.provider.infrastructure.persistence.po;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Data
@TableName("t_inventory")
public class InventoryPO {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long skuId;
    private Long warehouseId;
    private Integer availableStock;
    private Integer lockedStock;
    private Integer soldStock;
    private Integer lowStockThreshold;
    @Version
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}