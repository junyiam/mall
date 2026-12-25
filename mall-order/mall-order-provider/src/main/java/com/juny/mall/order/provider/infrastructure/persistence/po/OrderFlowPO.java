package com.juny.mall.order.provider.infrastructure.persistence.po;


import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 *
 * Created by jun.Y on 2026/12/25
 */
@Data
@TableName("t_order_flow")
public class OrderFlowPO {
    private Long id;
    private Long orderId;
    private String orderNo;
    private String operationType;
    private String fromStatus;
    private String toStatus;
    private String idempotencyKey;
    private Long operatorId;
    private String reason;
    private String traceId;
    private LocalDateTime createdAt;
}
