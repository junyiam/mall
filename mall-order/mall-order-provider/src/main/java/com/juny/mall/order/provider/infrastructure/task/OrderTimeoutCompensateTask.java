package com.juny.mall.order.provider.infrastructure.task;


import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.juny.mall.order.provider.application.service.OrderCancelAppService;
import com.juny.mall.order.provider.infrastructure.persistence.mapper.OrderMapper;
import com.juny.mall.order.provider.infrastructure.persistence.po.OrderPO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单超时关闭补偿任务。
 * <p>
 * 正常路径是延迟消息触发 {@code OrderTimeoutConsumer}——但延迟消息可能丢失
 * 定时任务扫描 {@code pay_deadline < now} 且状态为 PENDING_PAYMENT 的订单，
 * 补偿关闭。走 {@code idx_pay_deadline(pay_deadline, status)} 索引。
 * <p>
 * 每 5 分钟执行一次， 每次最多处理 200 条——避免大结果集。
 * 如果一次超过 200 条，说明延迟消息大面积 丢失或积压， 日志告警。
 * <p>
 * Created by jun.Y on 2026/12/25
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTimeoutCompensateTask {

    private static final int MAX_BATCH = 200;

    private final OrderMapper orderMapper;
    private final OrderCancelAppService cancelService;
    private final Clock clock;


    @Scheduled(cron = "0 */5 * * * ?")
    public void compensateTimeoutOrders() {
        LocalDateTime now = LocalDateTime.now(clock);
        List<OrderPO> expired = orderMapper.selectList(
                Wrappers.<OrderPO>lambdaQuery()
                        .select(OrderPO::getId,
                                OrderPO::getOrderNo,
                                OrderPO::getStatus,
                                OrderPO::getPayDeadline)
                        .eq(OrderPO::getStatus, "PENDING_PAYMENT")
                        .lt(OrderPO::getPayDeadline, now)
                        .orderByDesc(OrderPO::getPayDeadline)
                        .last("LIMIT " + MAX_BATCH));
        if (expired.isEmpty()) {
            return;
        }
        if (expired.size() >= MAX_BATCH) {
            log.warn("timeout compensate hit MAX_BATCH={}, possible delay message loss",
                    MAX_BATCH);
        }

        for (OrderPO po : expired) {
            try {
                cancelService.cancel(po.getUserId(), po.getId(), "TIMEOUT");
                log.info("timeout order compensated, orderId={}, orderNo={}",
                        po.getId(), po.getOrderNo());
            } catch (Exception e) {
                log.error("timeout order compensate failed, orderId={}", po.getId(), e);
            }
        }
    }
}
