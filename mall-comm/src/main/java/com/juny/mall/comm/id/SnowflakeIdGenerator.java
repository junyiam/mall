package com.juny.mall.comm.id;

import java.util.concurrent.locks.LockSupport;

/**
 * 生产级雪花 ID 生成器。
 * <p>
 * 布局：1 位符号 | 41 位时间戳 | 10 位 workerId | 12 位序列。
 * 单节点每毫秒 4096 个 ID，41 位时间戳可用约 69 年。
 * <p>
 * 时钟回拨处理：
 * <ul>
 *   <li>回拨 ≤ 5ms：自旋等待时钟追上，不抛异常</li>
 *   <li>回拨 &gt; 5ms：抛 {@link ClockBackwardsException}，拒绝发号</li>
 * </ul>
 * 年份接近 69 年时时间戳位溢出，抛 {@link IllegalStateException} 拒绝发号，
 * 不会回绕产生重复 ID。
 * <p>
 * 本类不依赖 Spring，构造器接收 workerId，便于单元测试直接 new。
 */
public final class SnowflakeIdGenerator {

    /** 自定义纪元：2024-01-01 00:00:00 UTC，一旦上线不可更改 */
    private static final long EPOCH = 1704067200000L;

    private static final long WORKER_ID_BITS = 10L;
    private static final long SEQUENCE_BITS = 12L;

    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);
    private static final long SEQUENCE_MASK = ~(-1L << SEQUENCE_BITS);

    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;
    private static final long TIMESTAMP_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;

    /** 小回拨的自旋等待上限 */
    private static final long MAX_BACKWARD_WAIT_MS = 5L;

    /** 41 位时间戳的最大值 */
    private static final long MAX_TIMESTAMP_DELTA = 1L << 41;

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

        // 时间戳位溢出保护：接近 69 年时拒绝发号，避免回绕产生重复 ID
        if (now - EPOCH >= MAX_TIMESTAMP_DELTA) {
            throw new IllegalStateException(
                    "snowflake epoch exhausted, now=" + now + ", epoch=" + EPOCH);
        }

        // 时钟回拨处理
        if (now < lastTimestamp) {
            long offset = lastTimestamp - now;
            if (offset <= MAX_BACKWARD_WAIT_MS) {
                LockSupport.parkNanos(offset * 1_000_000L);
                now = System.currentTimeMillis();
            }
            if (now < lastTimestamp) {
                throw new ClockBackwardsException(
                        "clock moved backwards by " + offset + "ms, "
                                + "lastTimestamp=" + lastTimestamp + ", now=" + now);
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

    private long waitNextMillis(long lastTimestamp) {
        long now = System.currentTimeMillis();
        while (now <= lastTimestamp) {
            now = System.currentTimeMillis();
        }
        return now;
    }
}