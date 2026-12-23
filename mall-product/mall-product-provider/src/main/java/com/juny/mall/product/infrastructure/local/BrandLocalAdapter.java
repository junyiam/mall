package com.juny.mall.product.infrastructure.local;


import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.juny.mall.product.api.dto.comm.BrandDTO;
import com.juny.mall.product.application.port.BrandPort;
import com.juny.mall.product.infrastructure.persistence.mapper.BrandMapper;
import com.juny.mall.product.infrastructure.persistence.po.BrandPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@Component
@RequiredArgsConstructor
public class BrandLocalAdapter implements BrandPort {

    private final BrandMapper brandMapper;

    private final Cache<Long, BrandDTO> cache = Caffeine.newBuilder()
            .maximumSize(2000)
            .expireAfterWrite(Duration.ofMinutes(30))
            .build();

    @Override
    public BrandDTO getById(Long brandId) {
        if (brandId == null) return null;
        return cache.get(brandId, this::loadFromDb);
    }

    private BrandDTO loadFromDb(Long brandId) {
        BrandPO po = brandMapper.selectById(brandId);
        if (po == null || po.getStatus() == 0) {
            return null;
        }
        return new BrandDTO(po.getId(), po.getBrandName(), po.getLogo());
    }
}
