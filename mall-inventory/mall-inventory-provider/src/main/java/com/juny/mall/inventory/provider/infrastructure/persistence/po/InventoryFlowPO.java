package com.juny.mall.inventory.provider.infrastructure.persistence.po;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 库存流水表 PO。
 * <p>
 * 自动流程（LOCK/RELEASE/CONFIRM）的流水：orderId 有值，reason/operatorId/idempotencyKey 为 null。
 * 手动调整（ADJUST_INCREASE/ADJUST_DECREASE/STOCKTAKE）的流水：
 * reason/operatorId/idempotencyKey 有值，orderId 为 null。
 * INIT 流水：quantity=initialStock，其余扩展字段为 null。
 * Created by jun.Y on 2026/12/18
 */
@Data
@TableName("t_inventory_flow")
public class InventoryFlowPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 库存记录ID */
    private Long inventoryId;

    /** SKU ID */
    private Long skuId;

    /** 操作类型：INIT/LOCK/RELEASE/CONFIRM/ADJUST_INCREASE/ADJUST_DECREASE/STOCKTAKE */
    private String operationType;

    /** 变更数量，始终为非负数 */
    private Integer quantity;

    /** 关联订单ID，自动流程（LOCK/RELEASE/CONFIRM）有值 */
    private Long orderId;

    /** 操作原因，手动调整时必填 */
    private String reason;

    /** 操作人ID，手动调整时必填 */
    private Long operatorId;

    /** 幂等键，手动调整时必填，唯一索引 uk_idempotency_key */
    private String idempotencyKey;

    /** 链路追踪ID */
    private String traceId;

    /** 创建时间 */
    private LocalDateTime createdAt;
}