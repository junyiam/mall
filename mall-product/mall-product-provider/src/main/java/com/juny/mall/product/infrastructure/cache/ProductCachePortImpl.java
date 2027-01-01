package com.juny.mall.product.infrastructure.cache;

import com.juny.mall.product.application.port.ProductCachePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 商品缓存失效端口实现：委托 {@link ProductCache}。
 * <p><b>调用时机</b>：应用层在事务 commit 后
 * （{@code AfterCommitExecutor}）调用——保证事务回滚时不误清缓存。
 * <p><b>不在此处打日志</b>：evict 是基础设施操作，成功无日志；失败（如 Caffeine
 * 内部异常理论上不发生）由应用层 {@code AfterCommitExecutor} 的异常处理兜底。
 * <p><b>与 Repository 共享缓存</b>：{@code ProductCachePortImpl} 与
 * {@code ProductRepositoryImpl} 注入同一个 {@link ProductCache} 组件——
 * 失效的缓存正是 Repository 读回源用的缓存。
 * <p>
 * Created by jun.Y on 2027/1/1
 */
@Component
@RequiredArgsConstructor
public class ProductCachePortImpl implements ProductCachePort {

    private final ProductCache productCache;

    @Override
    public void evict(Long productId) {
        productCache.evict(productId);
    }

    @Override
    public void evictAll() {
        productCache.evictAll();
    }
}
