package com.juny.mall.inventory.provider.infrastructure.mq.producer;

import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.inventory.provider.infrastructure.mq.message.InventoryChangedMessage;
import com.juny.mall.inventory.provider.infrastructure.mq.message.InventoryStockBatchMessage;
import com.juny.mall.inventory.provider.infrastructure.mq.message.LowStockAlertMessage;
import com.juny.mall.inventory.provider.infrastructure.mq.message.StockRecoveredMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 库存事件发布器。
 * <p>
 * <b>四类事件</b>：
 * <ol>
 *   <li>{@link #publishInventoryChanged} —— 单条库存变更，实时扣减/释放/确认/手动调整后发出，
 *       同步 {@code t_sku.stock} 的展示投影</li>
 *   <li>{@link #publishBatch} —— 批量库存快照，对账任务重推，同步发送失败抛异常</li>
 *   <li>{@link #publishLowStockAlertIfNeeded} —— 低库存告警，库存跌破阈值时发出</li>
 *   <li>{@link #publishStockRecovered} —— 库存恢复，从低于阈值回到高于阈值时发出</li>
 * </ol>
 * <b>事务协作</b>：前三个方法通过 {@code afterCommit} 发送——事务回滚时事件不发出。
 * 发送失败只打日志不回滚事务（库存事务已提交，不应因 MQ 失败撤销）。
 * 对账批量事件是同步发送，失败抛异常让对账任务记录并告警。
 * <p>
 * <b>调用方纪律</b>：
 * <ul>
 *   <li>{@code publishInventoryChanged} 的 {@code inventoryVersion} 必须是
 *       {@code inventoryRepository.update(inv)} 之后 {@code inv.getVersion()} 的值
 *       （仓储 update 成功会调用 {@code incrementVersion()}）</li>
 *   <li>{@code publishLowStockAlertIfNeeded} 的 {@code skuThreshold} 为 null 时使用
 *       全局配置 {@code mall.inventory.low-stock-threshold}</li>
 *   <li>{@code publishStockRecovered} 只在"库存从 ≤ 阈值 变到 > 阈值"时调用，
 *       调用方负责判断转换条件</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryEventPublisher {

    private static final String TOPIC_CHANGED = "inventory-changed-topic";
    private static final String TOPIC_BATCH = "inventory-stock-batch-topic";
    private static final String TOPIC_LOW_STOCK = "inventory-low-stock-topic";
    private static final String TOPIC_RECOVERED = "inventory-stock-recovered-topic";

    private final RocketMQTemplate rocketMQTemplate;

    /** 全局默认低库存阈值，SKU 级阈值未配置时使用 */
    @Value("${mall.inventory.low-stock-threshold:10}")
    private int defaultLowStockThreshold;

    // ==================== 单条库存变更 ====================

    /**
     * 发布单条库存变更事件。
     * 事务提交后发送，事务回滚时不发送。发送失败只打日志——库存事务已提交，
     * 由对账任务兜底补偿。
     *
     * @param skuId            SKU ID
     * @param availableStock   变更后的可售库存
     * @param inventoryVersion 当前 {@code t_inventory.version}（已含本次变更），
     *                         必须是 {@code inventoryRepository.update(inv)} 后
     *                         {@code inv.getVersion()} 的值
     */
    public void publishInventoryChanged(Long skuId, int availableStock,
                                        int inventoryVersion) {
        runAfterCommit("inventoryChanged",
                () -> doSendChanged(skuId, availableStock, inventoryVersion));
    }

    // ==================== 批量对账 ====================

    /**
     * 批量发布库存快照（对账任务使用）。
     * 同步发送，失败直接抛出异常——对账任务据此记录失败并告警。
     * 与单条事件的"失败只打日志"不同，批量消息是对账的唯一修复路径，
     * 发送失败必须让对账任务感知。
     */
    public void publishBatch(List<InventoryStockBatchMessage.InventoryStockItem> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        InventoryStockBatchMessage message = new InventoryStockBatchMessage(
                items, LocalDateTime.now());
        SendResult result = rocketMQTemplate.syncSend(TOPIC_BATCH, message);
        if (result.getSendStatus() != SendStatus.SEND_OK) {
            throw new IllegalStateException(
                    "batch stock message send not OK, status=" + result.getSendStatus()
                            + ", count=" + items.size());
        }
        log.info("batch stock message sent, count={}", items.size());
    }

    // ==================== 低库存告警 ====================

    /**
     * 低库存告警检查与发布。
     * 库存 {@code <= threshold} 时发出告警，否则直接返回。
     * 阈值来源：{@code skuThreshold} 非 null 时用 SKU 级阈值，
     * 为 null 时用全局默认 {@code mall.inventory.low-stock-threshold}。
     * <p>
     * 同一个 SKU 持续低库存时每次库存变更都会发出告警消息——
     * 消费端的 {@code LowStockAlertConsumer} 通过告警状态表做去重和级别升级判断，
     * 生产端不需要维护"是否已告警"的状态。
     */
    public void publishLowStockAlertIfNeeded(Long skuId, Long warehouseId,
                                             int availableStock, Integer skuThreshold) {
        int threshold = skuThreshold != null ? skuThreshold : defaultLowStockThreshold;
        if (availableStock > threshold) {
            return;
        }
        runAfterCommit("lowStockAlert",
                () -> doSendLowStockAlert(skuId, warehouseId, availableStock, threshold));
    }

    // ==================== 库存恢复 ====================

    /**
     * 发布库存恢复事件。
     * 只在库存从 {@code <= threshold} 变回 {@code > threshold} 时由调用方触发。
     * 调用方负责判断转换条件——本方法不做阈值判断，总是发送。
     * 消费端查告警状态表判断是否需要发恢复通知（不在 ALERTING 状态则跳过）。
     */
    public void publishStockRecovered(Long skuId, Long warehouseId,
                                      int availableStock) {
        runAfterCommit("stockRecovered",
                () -> doSendStockRecovered(skuId, warehouseId, availableStock));
    }

    // ==================== afterCommit 封装 ====================

    /**
     * 事务提交后执行动作。
     * 活跃事务同步中注册 afterCommit 回调；非事务环境直接执行；
     * 注册失败兜底直接执行。
     */
    private void runAfterCommit(String eventName, Runnable action) {
        try {
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(
                        new TransactionSynchronization() {
                            @Override
                            public void afterCommit() {
                                action.run();
                            }
                        });
            } else {
                // 调用方未在事务中（或已被 afterCommit 触发过一次）
                action.run();
            }
        } catch (Exception e) {
            log.error("failed to register afterCommit for {}, fallback to direct send",
                    eventName, e);
            action.run();
        }
    }

    // ==================== 实际发送 ====================

    private void doSendChanged(Long skuId, int availableStock, int inventoryVersion) {
        try {
            InventoryChangedMessage message = new InventoryChangedMessage(
                    skuId, availableStock, inventoryVersion,
                    LocalDateTime.now(),MDC.get(AuthConstants.MDC_TRACE_ID));
            SendResult result = rocketMQTemplate.syncSend(TOPIC_CHANGED, message);
            if (result.getSendStatus() != SendStatus.SEND_OK) {
                log.error("inventory changed send not OK, skuId={}, stock={}, "
                                + "version={}, status={}",
                        skuId, availableStock, inventoryVersion,
                        result.getSendStatus());
            } else {
                log.info("inventory changed sent, skuId={}, stock={}, version={}",
                        skuId, availableStock, inventoryVersion);
            }
        } catch (Exception e) {
            // 不回滚已提交的库存事务，由对账任务兜底
            log.error("inventory changed send failed, skuId={}, stock={}, version={}",
                    skuId, availableStock, inventoryVersion, e);
        }
    }

    private void doSendLowStockAlert(Long skuId, Long warehouseId,
                                     int availableStock, int threshold) {
        try {
            LowStockAlertMessage message = new LowStockAlertMessage(
                    skuId, warehouseId, availableStock, threshold, LocalDateTime.now());
            SendResult result = rocketMQTemplate.syncSend(TOPIC_LOW_STOCK, message);
            if (result.getSendStatus() != SendStatus.SEND_OK) {
                log.warn("low stock alert send not OK, skuId={}, stock={}, "
                                + "threshold={}, status={}",
                        skuId, availableStock, threshold, result.getSendStatus());
            } else {
                log.info("low stock alert sent, skuId={}, stock={}, threshold={}",
                        skuId, availableStock, threshold);
            }
        } catch (Exception e) {
            // 告警发送失败不回滚业务事务
            log.error("low stock alert send failed, skuId={}, stock={}, threshold={}",
                    skuId, availableStock, threshold, e);
        }
    }

    private void doSendStockRecovered(Long skuId, Long warehouseId,
                                      int availableStock) {
        try {
            StockRecoveredMessage message = new StockRecoveredMessage(
                    skuId, warehouseId, availableStock, LocalDateTime.now());
            SendResult result = rocketMQTemplate.syncSend(TOPIC_RECOVERED, message);
            if (result.getSendStatus() != SendStatus.SEND_OK) {
                log.warn("stock recovered send not OK, skuId={}, stock={}, status={}",
                        skuId, availableStock, result.getSendStatus());
            } else {
                log.info("stock recovered sent, skuId={}, stock={}",
                        skuId, availableStock);
            }
        } catch (Exception e) {
            log.error("stock recovered send failed, skuId={}, stock={}",
                    skuId, availableStock, e);
        }
    }
}