package com.juny.mall.product.api;


import com.juny.mall.product.api.dto.request.ListCategoriesRequest;
import com.juny.mall.product.api.dto.response.CategoryNodeResponse;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/26
 */
public interface CategoryApi {

    /**
     * 查询某父类目下的直接子类目列表。
     *
     * 按 {@code sort DESC, categoryId ASC} 排序——
     * 与 {@code idx_parent_status_sort} 索引一致。
     *
     * @param request parentId + includeDisabled
     * @return 子类目列表，parentId 不存在或无子类目
     */
    List<CategoryNodeResponse> listCategories(ListCategoriesRequest request);
}
