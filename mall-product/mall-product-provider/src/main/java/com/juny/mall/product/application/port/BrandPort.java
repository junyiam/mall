package com.juny.mall.product.application.port;


import com.juny.mall.product.api.dto.comm.BrandDTO;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
public interface BrandPort {
    BrandDTO getById(Long brandId);
}
