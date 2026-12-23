package com.juny.mall.inventory.provider.infrastructure.mq.message;


import java.time.LocalDateTime;

/**
 * 库存变更消息（单条，实时扣减/释放/确认/手动调整）。
 * <p>
 * <b>流转路径</b>：{@code mall-inventory} 的 {@code InventoryEventPublisher#publishInventoryChanged}
 * 在库存事务提交后发送 → RocketMQ {@code inventory-changed-topic} →
 * {@code mall-product-provider} 的 {@code InventoryChangedConsumer} 消费，
 * 回写 {@code t_sku.stock} 的展示投影。
 * <p>
 * <b>字段设计的取舍</b>：
 * <ul>
 *   <li>{@code skuId}：唯一标识，消费端按此定位 {@code t_sku} 行</li>
 *   <li>{@code availableStock}：变更后的可售库存，消费端直接写入 {@code t_sku.stock}</li>
 *   <li>{@code inventoryVersion}：来自 {@code t_inventory.version}，
 *       消费端 {@code updateStockIfNewer} 用 {@code WHERE stock_version < ?} 防乱序</li>
 *   <li>{@code changedAt}：事件产生时间，用于排障和追踪延迟，不参与业务判断</li>
 *   <li>{@code traceId}：链路追踪，消费端写入 MDC 使同步链路与生产链路日志可关联</li>
 * </ul>
 * <b>不包含的字段</b>：
 * <ul>
 *   <li>{@code operationType}（LOCK/RELEASE/CONFIRM/ADJUST_INCREASE 等）：
 *       消费端只需要"最新的 availableStock 是多少"，不需要知道它是怎么变的。
 *       操作类型已在 {@code t_inventory_flow} 中记录，消息体不需要重复携带</li>
 *   <li>{@code orderId}：仅与订单流程有关，库存同步的消费端不关心订单</li>
 *   <li>{@code lockedStock}/{@code soldStock}：{@code t_sku.stock} 只映射 {@code availableStock}，
 *       其他维度不展示，不需要传输</li>
 *   <li>{@code warehouseId}：当前消费端只维护单仓展示（{@code t_sku.stock} 无仓库维度），
 *       多仓场景来临时再扩展——但那时需要改消息体和消费端，属于不兼容变更</li>
 * </ul>
 * <b>版本兼容性</b>：
 * <ul>
 *   <li>新增字段：RocketMQ JSON 反序列化时未知字段被忽略（{@code FAIL_ON_UNKNOWN_PROPERTIES=false}），
 *       消费端不感知，兼容</li>
 *   <li>删除字段：消费端如果引用该字段会读不到值（null/0），语义变了，
 *       必须递增 {@code @DubboService(version)} 或换 topic，不兼容</li>
 *   <li>改字段类型（如 {@code int} → {@code long}）：JSON 层面兼容，
 *       但 Java 侧需要同步改 PO 和消费端，属于不兼容</li>
 * </ul>
 * <b>序列化</b>：RocketMQ Spring Boot Starter 默认用 Jackson JSON 序列化 record 类型，
 * 需要 {@code jackson-datatype-jsr310}（Spring Boot BOM 已包含）支持
 * {@code LocalDateTime}。如果使用 {@code Protobuf} 或 {@code Hessian}，需要额外的
 * 序列化器配置——当前不引入，保持 JSON 的可读性和跨语言兼容性。
 * Created by jun.Y on 2026/12/18
 */
public record InventoryChangedMessage(
        Long skuId,
        int availableStock,
        int inventoryVersion,
        LocalDateTime changedAt,
        String traceId
) {

    /**
     * 紧凑构造器：基础校验。
     * 生产端和消费端都可能构造此对象（消费端反序列化时通过反射/Jackson 绕过构造器，
     * 但生产端通过 {@code new InventoryChangedMessage(...)} 构造时会被校验）。
     */
    public InventoryChangedMessage {
        if (skuId == null || skuId <= 0) {
            throw new IllegalArgumentException("skuId must be positive, got " + skuId);
        }
        if (availableStock < 0) {
            throw new IllegalArgumentException(
                    "availableStock must be non-negative, got " + availableStock);
        }
        if (inventoryVersion < 0) {
            throw new IllegalArgumentException(
                    "inventoryVersion must be non-negative, got " + inventoryVersion);
        }
        if (changedAt == null) {
            throw new IllegalArgumentException("changedAt must not be null");
        }
        // traceId 允许为 null——某些调用路径（如测试或运维手动触发）可能没有 MDC 上下文
    }
}