package com.juny.mall.product.infrastructure.id;

import java.util.concurrent.locks.LockSupport;

/**
 * 生产级雪花 ID 生成器。
 * 布局：1 位符号 | 41 位时间戳 | 10 位 workerId | 12 位序列
 * 单节点每毫秒 4096 个 ID，41 位时间戳可用约 69 年。
 */
public final class SnowflakeIdGenerator {

    /** 自定义纪元：2024-01-01 00:00:00 UTC，一旦上线不可更改 */
    private static final long EPOCH = 1704067200000L;

    private static final long WORKER_ID_BITS = 10L;
    private static final long SEQUENCE_BITS = 12L;

    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);   // 1023
    private static final long SEQUENCE_MASK = ~(-1L << SEQUENCE_BITS);    // 4095

    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;            // 12
    private static final long TIMESTAMP_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS; // 22

    /** 小回拨的自旋等待上限，超过此值拒绝发号 */
    private static final long MAX_BACKWARD_WAIT_MS = 5L;

    private final long workerId;

    private long lastTimestamp = -1L;
    private long sequence = 0L;

    public SnowflakeIdGenerator(long workerId) {
        if (workerId < 0 || workerId > MAX_WORKER_ID) {
            throw new IllegalArgumentException(
                    "workerId must be in [0, " + MAX_WORKER_ID + "], got " + workerId);
        }
        this.workerId = workerId;
    }

    public synchronized long nextId() {
        long now = System.currentTimeMillis();

        if (now < lastTimestamp) {
            handleClockBackwards(now);
            now = System.currentTimeMillis();
            if (now < lastTimestamp) {
                throw new ClockBackwardsException(
                        "clock still behind after wait, last=" + lastTimestamp + ", now=" + now);
            }
        }

        if (now == lastTimestamp) {
            sequence = (sequence + 1) & SEQUENCE_MASK;
            if (sequence == 0) {
                now = waitNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0L;
        }

        lastTimestamp = now;

        return ((now - EPOCH) << TIMESTAMP_SHIFT)
                | (workerId << WORKER_ID_SHIFT)
                | sequence;
    }

    private void handleClockBackwards(long now) {
        long offset = lastTimestamp - now;
        if (offset <= MAX_BACKWARD_WAIT_MS) {
            LockSupport.parkNanos(offset * 1_000_000L);
        } else {
            throw new ClockBackwardsException(
                    "clock moved backwards by " + offset
                            + "ms, exceeds tolerance " + MAX_BACKWARD_WAIT_MS + "ms");
        }
    }

    private long waitNextMillis(long lastTimestamp) {
        long now = System.currentTimeMillis();
        while (now <= lastTimestamp) {
            now = System.currentTimeMillis();
        }
        return now;
    }
}