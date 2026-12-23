package com.juny.mall.product.application.port;


import com.juny.mall.product.api.dto.comm.CategoryDTO;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
public interface CategoryPort {
    CategoryDTO getById(Long categoryId);
}
