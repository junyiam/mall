package com.juny.mall.product.infrastructure.generate;


import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.application.port.generate.ProductNoPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 商品业务编码生成端口实现：Redis INCR 跨实例唯一 + 时钟回拨保护。
 * <p><b>格式</b>：{@code P + yyyyMMdd + 6位每日序列}，如 {@code P20261210000001}。
 * <p><b>相比单机版 ProductNoGenerator 的改进</b>：
 * <ul>
 *   <li>序列用 Redis INCR——跨实例全局唯一（单机版内存序列在多副本部署下重复）</li>
 *   <li>重启不丢序列（Redis 持久化）</li>
 *   <li>时钟回拨 fail-fast 抛异常——不再用 {@code awaitDateAfter} 阻塞请求线程</li>
 * </ul>
 * <p><b>时钟回拨保护</b>：Redis 存 {@code mall:product:no:lastDate}（最近一次发号日期）——
 * INCR 前先比较 today 与 lastDate，若 today < lastDate 抛异常（不生成重复序列）。
 * <p><b>fail-fast</b>：Redis 不可用 → 抛 {@code SystemException(PRODUCT_ID_GENERATE_FAILED)}
 * ——不 fallback 到本地生成（会重复）。
 * <p><b>时区</b>：{@code LocalDate.now()} 依赖 JVM 时区，CLAUDE.md §12 要求
 * {@code TZ=Asia/Shanghai}。
 * <p>
 * Created by jun.Y on 2027/1/1
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductNoPortImpl implements ProductNoPort {

    private static final String SEQ_KEY_PREFIX = "mall:product:no:seq:";
    private static final String LAST_DATE_KEY = "mall:product:no:lastDate";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final Duration SEQ_TTL = Duration.ofHours(48);
    private static final Duration LAST_DATE_TTL = Duration.ofDays(2);
    private static final long MAX_SEQ = 999_999L;
    private static final String PREFIX = "P";

    private final StringRedisTemplate redisTemplate;

    @Override
    public String nextProductNo() {
        String date = LocalDate.now().format(DATE_FMT);

        // ① 时钟回拨保护：today < lastDate 则拒绝发号（分布式版 ClockBackwardsException）
        String lastDate = redisTemplate.opsForValue().get(LAST_DATE_KEY);
        if (lastDate != null && date.compareTo(lastDate) < 0) {
            log.error("clock moved backwards, lastDate={}, today={}", lastDate, date);
            throw new SystemException(ProductErrorCode.PRODUCT_ID_GENERATE_FAILED);
        }
        // 更新 lastDate（仅在日期前进时更新，避免回拨后又被写回）
        if (lastDate == null || date.compareTo(lastDate) > 0) {
            redisTemplate.opsForValue().set(LAST_DATE_KEY, date, LAST_DATE_TTL);
        }

        // ② Redis INCR 跨实例唯一序列
        String key = SEQ_KEY_PREFIX + date;
        Long seq;
        try {
            seq = redisTemplate.opsForValue().increment(key);
            if (seq != null && seq == 1L) {
                redisTemplate.expire(key, SEQ_TTL);
            }
        } catch (Exception e) {
            log.error("product no sequence increment failed, date={}", date, e);
            throw new SystemException(ProductErrorCode.PRODUCT_ID_GENERATE_FAILED, e);
        }
        if (seq == null) {
            log.error("product no sequence is null, date={}", date);
            throw new SystemException(ProductErrorCode.PRODUCT_ID_GENERATE_FAILED);
        }
        if (seq > MAX_SEQ) {
            log.error("product no sequence out of range, date={}, seq={}", date, seq);
            throw new SystemException(ProductErrorCode.PRODUCT_ID_GENERATE_FAILED);
        }
        return PREFIX + date + String.format("%06d", seq);
    }
}