package com.juny.mall.product.infrastructure.id;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 商品编码生成器：1 位前缀 + 8 位日期 + 6 位序列 = 15 位字符串。
 * 线程安全，单节点单日上限 999999 个编码，跨日序列自动重置。
 * Created by jun.Y on 2026/12/10
 */
public final class ProductNoGenerator {

    private static final String PREFIX = "P";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final int MAX_SEQUENCE = 999_999;
    /** 时钟回拨容忍窗口：日期回退超过 1 天视为严重故障 */
    private static final long MAX_BACKWARD_DAYS = 1L;

    private final TimeSource timeSource;

    private LocalDate lastDate = null;
    private int sequence = 0;

    public ProductNoGenerator() {
        this(TimeSource.system());
    }

    /** 包级可见，供单元测试注入可控时钟 */
    ProductNoGenerator(TimeSource timeSource) {
        this.timeSource = timeSource;
    }

    public synchronized String nextProductNo() {
        LocalDate today = timeSource.currentDate();

        // ① 时钟回拨：日期回退超过容忍窗口则拒绝发号
        if (lastDate != null && today.isBefore(lastDate)) {
            long offset = lastDate.toEpochDay() - today.toEpochDay();
            if (offset > MAX_BACKWARD_DAYS) {
                throw new ClockBackwardsException(
                        "date moved backwards by " + offset + " day(s), lastDate="
                                + lastDate + ", today=" + today);
            }
            // 小回拨：等待日期追上 lastDate，不重复使用已发出的序列
            timeSource.awaitDateAfter(lastDate);
            today = timeSource.currentDate();
        }

        // ② 跨日重置序列
        if (!today.equals(lastDate)) {
            lastDate = today;
            sequence = 0;
        } else {
            if (sequence >= MAX_SEQUENCE) {
                // 单日序列耗尽：等待次日
                timeSource.awaitDateAfter(lastDate);
                lastDate = timeSource.currentDate();
                sequence = 0;
            } else {
                sequence++;
            }
        }

        return PREFIX + today.format(DATE_FMT) + String.format("%06d", sequence);
    }
}