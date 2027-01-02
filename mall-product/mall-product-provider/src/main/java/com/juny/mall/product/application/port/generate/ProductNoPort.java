package com.juny.mall.product.application.port.generate;

/**
 * 商品业务编码生成端口。
 * <p>
 * 编码格式：{@code P + yyyyMMdd + 6位每日序列}，如 {@code P20261210000001}。
 * <p>
 * 实现用 Redis INCR 跨实例唯一 + lastDate 时钟回拨保护——
 * 多实例部署不重复，fail-fast 不 fallback。
 * <p>
 * Created by jun.Y on 2027/1/1
 */
public interface ProductNoPort {

    /**
     * 生成下一个商品编码。跨实例全局唯一；单日上限 999999；
     * 时钟回拨/序列耗尽 → 抛 {@code SystemException(PRODUCT_ID_GENERATE_FAILED)}。
     */
    String nextProductNo();
}
