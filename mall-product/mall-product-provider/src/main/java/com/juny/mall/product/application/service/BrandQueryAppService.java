package com.juny.mall.product.application.service;


import com.juny.mall.product.api.dto.request.ListBrandsRequest;
import com.juny.mall.product.api.dto.response.BrandNodeResponse;
import com.juny.mall.product.application.port.query.BrandQueryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 品牌查询用例（不分页）。
 * <p>
 * 薄应用服务：请求归一化（record 紧凑构造器已处理 includeDisabled=null）、
 * 委派 {@link BrandQueryPort}、记录日志；不承载业务规则，不直接注入 Mapper。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BrandQueryAppService {

    private final BrandQueryPort brandQueryPort;

    /**
     * 查询全部品牌。
     *
     * @param request includeDisabled=true 返回含禁用品牌的全量列表
     * @return 品牌节点列表（按 brandId 升序），无数据为空列表
     */
    public List<BrandNodeResponse> listBrands(ListBrandsRequest request) {
        boolean includeDisabled = Boolean.TRUE.equals(request.includeDisabled());
        List<BrandNodeResponse> brands = brandQueryPort.listAll(includeDisabled);
        log.info("brand list queried, includeDisabled={}, count={}",
                includeDisabled, brands.size());
        return brands;
    }
}
