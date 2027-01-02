package com.juny.mall.product.infrastructure.cache;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

/**
 * 两级缓存 L1 失效广播监听器。
 * <p>
 * 收到 {@code mall:product:detail:evict} 频道消息后清本地 L1——多实例部署下
 * 所有实例的 Caffeine 缓存同步失效。
 *
 * <b>可靠性兜底</b>： Redis pub/sub 不保证送达——靠 L1 短 TTL（5min）兜底。
 * 最长 5 分钟自动过期。
 * <p>
 * Created by jun.Y on 2027/1/2
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductDetailEvictListener implements MessageListener {

    private final ProductDetailLocalCache localCache;

    @Override
    public void onMessage(Message message, byte[] pattern) {
        String body = new String(message.getBody());
        try {
            localCache.evict(Long.valueOf(body));
            log.debug("L1 detail cache evicted by broadcast, productId={}", body);
        } catch (NumberFormatException e) {
            log.warn("invalid detail evict message, body={}", body);
        }
    }
}
