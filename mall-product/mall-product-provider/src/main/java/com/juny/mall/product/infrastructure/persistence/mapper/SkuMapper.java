package com.juny.mall.product.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.juny.mall.product.infrastructure.persistence.po.SkuPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@Mapper
public interface SkuMapper extends BaseMapper<SkuPO> {

    @Select("""
            SELECT id, product_id, sku_code, sku_name, price, market_price,
                   stock, sku_image, attributes, status
            FROM t_sku
            WHERE product_id = #{productId} AND deleted = 0
            ORDER BY id
            """)
    List<SkuPO> selectAdminSkusByProductId(@Param("productId") Long productId);

    @Select("""
            SELECT id, product_id, sku_code, sku_name, price, market_price,
                   sku_image, attributes, status
            FROM t_sku
            WHERE id = #{skuId} AND deleted = 0       
            """)
    SkuPO selectSnapshotById(@Param("skuId") Long skuId);

    @Update("""
            UPDATE t_sku
            SET price = COALESCE(#{price}, price),
                market_price = COALESCE(#{marketPrice}, market_price),
                updated_at = NOW(3)
            WHERE id = #{skuId} AND product_id = #{productId} AND deleted = 0;
            """)
    int updatePriceByProductAndSku(@Param("productId") Long productId,
                                   @Param("skuId") Long skuId,
                                   @Param("price") BigDecimal price,
                                   @Param("marketPrice") BigDecimal marketPrice);
}
