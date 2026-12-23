package com.juny.mall.product.application.command;


/**
 * 商品列表查询命令。
 * 由 ProductApiConverter 从 ListProductRequest 转换而来。
 * 校验已在 API 层通过 @Valid 完成，此处不再重复声明 Jakarta Validation 注解。
 * <p>
 * 所有过滤条件均为可选，null 表示不按该条件过滤。
 * 分页参数在紧凑构造器中归一化为默认值，保证下游 Mapper 不会收到 null。
 * Created by jun.Y on 2026/12/11
 */
public record ListProductCommand(
        Long categoryId,
        String status,
        String keyword,
        int pageNum,
        int pageSize
) {
    public ListProductCommand {
        if (pageNum <= 0) {
            pageNum = 1;
        }
        if (pageSize <= 0) {
            pageSize = 20;
        }
        if (pageSize > 100) {
            pageSize = 100;
        }
    }
}