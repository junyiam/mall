package com.juny.mall.order.provider.infrastructure.id;


import com.juny.mall.order.provider.application.port.OrderNoPort;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * 订单号生成器：14位时间 + 2 位节点 + 6位序列 = 22 位纯数字。
 * 节点位取自 workId，基数 200 的 order 服务 在 200～299 范围内，
 * 节点位 = workerId % 100。
 * <p>
 * Created by jun.Y on 2026/12/23
 */
public class OrderNoGenerator implements OrderNoPort {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter TS_FMT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final int MAX_SEQUENCE = 999_999;

    private final int nodeId;
    private long lastSecond = -1L;
    private int sequence = 0;

    public OrderNoGenerator(long workerId) {
        this.nodeId = (int) (workerId % 100);
    }

    @Override
    public synchronized String nextOrderNo() {
        long second = System.currentTimeMillis() / 1000;
        if (second == lastSecond) {
            if (sequence >= MAX_SEQUENCE) {
                while ((second = System.currentTimeMillis() / 1000) <= lastSecond) {
                    Thread.onSpinWait();
                }
                sequence = 0;
            } else {
                sequence++;
            }
        } else {
            sequence = 0;
        }
        lastSecond = second;
        String ts = TS_FMT.format(Instant.ofEpochSecond(second).atZone(ZONE));
        return ts + String.format("%02d%06d", nodeId, sequence);
    }
}
