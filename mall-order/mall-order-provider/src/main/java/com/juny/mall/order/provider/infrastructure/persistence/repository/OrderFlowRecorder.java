package com.juny.mall.order.provider.infrastructure.persistence.repository;


import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.id.SnowflakeIdGenerator;
import com.juny.mall.order.provider.infrastructure.persistence.mapper.OrderFlowMapper;
import com.juny.mall.order.provider.infrastructure.persistence.po.OrderFlowPO;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 *  订单操作流水写入器。
 *  每次状态变更写一条流水，记录 from/to 状态、操作人、原因——
 *  供审计和故障。流水表的 uk_order_operation_idem 唯一索引兜底并发幂等。
 * Created by jun.Y on 2026/12/25
 */
@Component
@RequiredArgsConstructor
public class OrderFlowRecorder {

    private final OrderFlowMapper flowMapper;
    private final SnowflakeIdGenerator idGen;
    private final Clock clock;

    public void record(Long orderId, String orderNo, String operationType,
                       String fromStatus, String toStatus,
                       String idempotencyKey, Long operatorId, String reason) {
        OrderFlowPO flow = new OrderFlowPO();
        flow.setId(idGen.nextId());
        flow.setOrderId(orderId);
        flow.setOrderNo(orderNo);
        flow.setOperationType(operationType);
        flow.setFromStatus(fromStatus);
        flow.setToStatus(toStatus);
        flow.setIdempotencyKey(idempotencyKey);
        flow.setOperatorId(operatorId);
        flow.setReason(reason);
        flow.setTraceId(MDC.get(AuthConstants.MDC_TRACE_ID));
        flow.setCreatedAt(LocalDateTime.now(clock));
        flowMapper.insert(flow);
    }
}
