package com.juny.mall.order.provider.application.command;


import java.io.Serializable;

/**
 *
 * Created by jun.Y on 2026/12/25
 */
public record ListOrderCommand(
        Long userId,
        String status,
        int pageNum,
        int pageSize

) implements Serializable {
    public ListOrderCommand {
        if (pageNum <= 0) pageNum = 1;
        if (pageSize <= 0) pageSize = 20;
        if (pageSize > 100) pageSize = 100;
    }
}
