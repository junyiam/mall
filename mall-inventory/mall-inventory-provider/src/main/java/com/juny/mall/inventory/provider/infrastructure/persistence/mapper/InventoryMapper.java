package com.juny.mall.inventory.provider.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.juny.mall.inventory.provider.infrastructure.persistence.po.InventoryPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Mapper
public interface InventoryMapper extends BaseMapper<InventoryPO> {

    /**
     * 查询库存并加行锁（SELECT ... FOR UPDATE）。
     * 用于 LOCK / RELEASE / CONFIRM 场景，防止并发扣减导致超卖。
     * 必须在事务中调用。
     */
    @Select("""
            SELECT id, sku_id, warehouse_id, available_stock, locked_stock,
                   sold_stock, version
            FROM t_inventory
            WHERE sku_id = #{skuId} AND warehouse_id = #{warehouseId}
            FOR UPDATE
            """)
    InventoryPO selectForUpdate(@Param("skuId") Long skuId,
                                @Param("warehouseId") Long warehouseId);

    /**
     * 无锁查询，用于快照查询
     */
    @Select("""
            SELECT id, sku_id, warehouse_id, available_stock, locked_stock,
                   sold_stock, version
            FROM t_inventory
            WHERE sku_id = #{skuId} AND warehouse_id = #{warehouseId}
            """)
    InventoryPO selectBySkuId(@Param("skuId") Long skuId,
                              @Param("warehouseId") Long warehouseId);

    /**
     * 批量查询库存快照，走 uk_sku_warehouse 索引
     */
    @Select("""
            <script>
            SELECT id, sku_id, warehouse_id, available_stock, locked_stock,
                  sold_stock, low_stock_threshold, version
            FROM t_inventory
            WHERE warehouse_id = #{warehouseId}
              AND sku_id IN
              <foreach collection="skuIds" item="skuId" open="(" separator="," close=")">
                #{skuId}
              </foreach>
            </script>
            """)
    List<InventoryPO> selectBySkuIds(@Param("skuIds") List<Long> skuIds,
                                     @Param("warehouseId") Long warehouseId);

    /**
     * 更新 SKU 级预警值
     */
    @Update("""
            UPDATE t_inventory
            SET low_stock_threshold = #{threshold},
                updated_at = #{updatedAt}
            WHERE sku_id = #{skuId} AND warehouse_id = #{warehouseId}
            """)
    int updateThreshold(@Param("skuId") Long skuId,
                        @Param("warehouseId") Long warehouseId,
                        @Param("threshold") Integer threshold,
                        @Param("updatedAt")LocalDateTime updatedAt);
}
