package com.juny.mall.product.application.port.cache;

import com.juny.mall.product.api.dto.response.ProductDetailResponse;

import java.util.Optional;

/**
 * 商品详情两级缓存端口（Caffeine L1 + Redis L2）。
 * <p><b>缓存对象</b>：{@link ProductDetailResponse}（DTO 读模型）——不是聚合根。
 * <p><b>读路径</b>：{@link #get} —— L1 命中返回；miss → L2 命中 → 回填 L1 → 返回；
 * 都 miss 返回 empty（应用服务回源 Repository 后 {@link #put}）。
 * <p><b>写路径</b>：{@link #put} —— 写 L1 + L2。
 * <p><b>失效路径</b>：{@link #evict} —— 清本实例 L1 + 删 L2 + 广播所有实例清 L1。
 * <p><b>调用时机</b>：写路径的 {@code evict} 在 {@code afterCommit} 执行
 * （{@code AfterCommitExecutor}）——事务回滚不误清缓存（§5.4）。
 * <p>
 * Created by jun.Y on 2027/1/2
 */
public interface ProductDetailCachePort {

    Optional<ProductDetailResponse> get(Long productId);

    void put(Long productId, ProductDetailResponse detail);

    void evict(Long productId);
}
