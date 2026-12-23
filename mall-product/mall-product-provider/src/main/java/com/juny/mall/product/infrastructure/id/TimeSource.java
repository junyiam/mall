package com.juny.mall.product.infrastructure.id;


import java.time.LocalDate;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public interface TimeSource {

    LocalDate currentDate();

    /**
     * 阻塞直到 currentDate() 超过 targetDate，生产实现用短暂 sleep 分段等待
     */
    default void awaitDateAfter(LocalDate targetDate) {
        while (!currentDate().isAfter(targetDate)) {
            try {
                Thread.sleep(200L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted while waiting for date rollover", e);
            }
        }
    }

    static TimeSource system() {
        return LocalDate::now;
    }
}