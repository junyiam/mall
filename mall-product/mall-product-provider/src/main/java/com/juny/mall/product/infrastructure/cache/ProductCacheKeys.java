package com.juny.mall.product.infrastructure.cache;

/**
 * 商品缓存 key 集中定义。
 * <p>
 * {@code mall:product:{model}:{id}}——{@code mall} 前缀避免多项目共库冲突。
 * <p>
 * Created by jun.Y on 2027/1/2
 */
public final class ProductCacheKeys {

    private ProductCacheKeys() {
        throw new UnsupportedOperationException("utility class must not be instantiated");
    }

    private static final String DETAIL_PREFIX = "mall:product:detail:";

    /**
     * 商品详情缓存 key (两级缓存 L2)
     */
    public static String detail(Long productId) {
        return DETAIL_PREFIX + productId;
    }

    /**
     * 商品详情 L1 失效广播频道
     */
    public static final String DETAIL_EVICT_CHANNEL = "mail:product:detail:evict";
}
