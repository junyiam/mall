package com.juny.mall.inventory.provider.domain.model.aggregate;


import com.juny.mall.inventory.provider.domain.exception.InventoryDomainException;
import com.juny.mall.inventory.provider.domain.model.valueobject.SkuId;

/**
 * 库存聚合根。
 * 守护三个不变量。
 * 1. available_stock >= 0
 * 2. locked_stock >= 0
 * 3. 总是守恒：available + locked + sold 在 INIT / LOCK / RELEASE / CONFIRM 过程中不变
 * <p>
 * Created by jun.Y on 2026/12/17
 */
public class Inventory {

    private Long id;
    private SkuId skuId;
    private Long warehouseId;
    private int availableStock;
    private int lockedStock;
    private int soldStock;
    private int version;

    private Inventory() {
    }

    // ==================== 工厂方法 ====================

    public static Inventory initialize(SkuId skuId, Long warehouseId, int initialStock) {
        if (initialStock < 0) {
            throw new InventoryDomainException("初始库存不能为负数");
        }
        Inventory inv = new Inventory();
        inv.skuId = skuId;
        inv.warehouseId = warehouseId;
        inv.availableStock = initialStock;
        inv.lockedStock = 0;
        inv.soldStock = 0;
        return inv;
    }

    public static Inventory reconstitute(Long id, SkuId skuId, Long warehouseId,
                                         int available, int locked, int sold, int version) {
        Inventory inv = new Inventory();
        inv.id = id;
        inv.skuId = skuId;
        inv.warehouseId = warehouseId;
        inv.availableStock = available;
        inv.lockedStock = locked;
        inv.soldStock = sold;
        inv.version = version;
        return inv;
    }

    // ==================== 状态变更 ====================

    /**
     * 锁定库存：available -> locked
     */
    public void lock(int quantity) {
        if (quantity < 0) {
            throw new InventoryDomainException("锁定数量必须大于0");
        }
        if (availableStock < quantity) {
            throw new InventoryDomainException(
                    "库存不足，当前可售=" + availableStock + ", 需要=" + quantity);

        }
        this.availableStock -= quantity;
        this.lockedStock += quantity;
    }

    /**
     * 释放锁定：locked -> available
     */
    public void release(int quantity) {
        if (quantity <= 0) {
            throw new InventoryDomainException("释放数量必须大于0");
        }
        if (lockedStock < quantity) {
            throw new InventoryDomainException(
                    "锁定库存不足，当前锁定=" + lockedStock + ", 需要释放=" + quantity);
        }
        this.lockedStock -= quantity;
        this.availableStock += quantity;
    }

    /**
     * 确认扣减：locked -> sold
     */
    public void confirm(int quantity) {
        if (quantity < 0) {
            throw new InventoryDomainException("确认数量必须大于0");
        }
        if (lockedStock < quantity) {
            throw new InventoryDomainException(
                    "锁定库存不足，当前锁定=" + lockedStock + "，需要确认=" + quantity);
        }
        this.lockedStock -= quantity;
        this.soldStock += quantity;
    }

    // ==================== 手动调整 ====================

    /**
     * 增量调整可用库存：补货 +N 报损 -N
     * delta 不能为 0; 调整后 available 不能为负
     * 不触碰 locked_stock 和 sold_stock——锁定的库存只能由订单流程释放/确认。
     */
    public void adjustAvailable(int delta) {
        if (delta == 0) {
            throw new InventoryDomainException("调整数量不能为0");
        }

        int newAvailable = availableStock + delta;
        if (newAvailable < 0) {
            throw new InventoryDomainException(
                    "调整后可用库存不能为负数，当前=" + availableStock + "，调整=" + delta);
        }
        this.availableStock = newAvailable;
    }

    /**
     * 盘点：将可用库存设为指定值。
     * 目标值不能为负。 不触碰 locked_stock 和 sold_stock。
     * 允许把 available 设为 0——锁定的库存只能由订单流程释放/确认。
     */
    public void setAvailableStock(int targetStock) {
        if (targetStock < 0) {
            throw new InventoryDomainException("目录库存不能为负数");
        }
        this.availableStock = targetStock;
    }

    // ==================== version 同步 ====================

    /**
     * 仓储 update 成功后调用，让领域对象与数据库版本同步。
     * 调用时机：InventoryRepositoryImpl.update 中的 updateById 返回 > 0 之后 。
     * 后续发事件时携带的 inventoryVersion 是递增后的新值。
     */
    public void incrementVersion() {
        this.version++;
    }

    public void assignId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public SkuId getSkuId() {
        return skuId;
    }

    public Long getWarehouseId() {
        return warehouseId;
    }

    public int getAvailableStock() {
        return availableStock;
    }

    public int getLockedStock() {
        return lockedStock;
    }

    public int getSoldStock() {
        return soldStock;
    }

    public int getVersion() {
        return version;
    }
}
