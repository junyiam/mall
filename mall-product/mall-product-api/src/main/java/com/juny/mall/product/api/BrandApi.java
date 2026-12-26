package com.juny.mall.product.api;


import com.juny.mall.product.api.dto.request.ListBrandsRequest;
import com.juny.mall.product.api.dto.response.BrandNodeResponse;

import java.util.List;

/**
 * 品牌 Dubbo 契约。
 * <p>
 * 当前提供后台不分页品牌列表；品牌为低频变更的本地字典表，
 * Provider 侧经 Caffeine 缓存承载读压力。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
public interface BrandApi {

    /**
     * 查询全部品牌（不分页）。
     *
     * @param request includeDisabled=true 时包含禁用品牌，否则只返回启用品牌
     * @return 品牌列表，按 brandId 升序；无数据时返回空列表（不返回 null）
     */
    List<BrandNodeResponse> listBrands(ListBrandsRequest request);
}
