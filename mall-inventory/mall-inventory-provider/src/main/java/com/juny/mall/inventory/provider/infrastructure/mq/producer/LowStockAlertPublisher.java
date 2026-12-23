package com.juny.mall.inventory.provider.infrastructure.mq.producer;


import com.juny.mall.inventory.provider.infrastructure.mq.message.LowStockAlertMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * 告警发布器
 * Created by jun.Y on 2026/12/19
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LowStockAlertPublisher {

    private final RocketMQTemplate rocketMQTemplate;
    private final Clock clock;

    /**
     * 低库存告警阈值， 低于些值触发告警
     */
    @Value("${mall.inventory.low-stock-threshold:10}")
    private int threshold;

    public void checkAndPublish(Long skuId, Long warehouseId, int availableStock) {
        if (availableStock > threshold) {
            return;
        }

        try {
            LowStockAlertMessage message = new LowStockAlertMessage(
                    skuId, warehouseId, availableStock, threshold, LocalDateTime.now(clock));
            rocketMQTemplate.convertAndSend("inventory-low-stock-topic", message);
            log.warn("low stock alert published, skuId={}, available={}, threshold={}",
                    skuId, availableStock, threshold);
        } catch (Exception e) {
            // 告警事件发送失败不影响库存主流程
            log.error("low stock alert send failed, skuId={}", skuId, e);
        }
    }
}
