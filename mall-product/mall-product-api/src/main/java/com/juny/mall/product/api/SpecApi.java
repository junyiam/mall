package com.juny.mall.product.api;


import com.juny.mall.product.api.dto.request.CreateSpecGroupRequest;
import com.juny.mall.product.api.dto.request.CreateSpecParamRequest;
import com.juny.mall.product.api.dto.request.UpdateSpecGroupRequest;
import com.juny.mall.product.api.dto.request.UpdateSpecParamRequest;
import com.juny.mall.product.api.dto.response.SpecGroupResponse;
import com.juny.mall.product.api.dto.response.SpecParamResponse;

import java.util.List;

/**
 * 规格模板 Dubbo 契约
 * <p>
 * Created by jun.Y on 2026/12/28
 */
public interface SpecApi {

    // ==================== 规格组 ====================

    SpecGroupResponse createGroup(CreateSpecGroupRequest request);

    SpecGroupResponse updateGroup(UpdateSpecGroupRequest request);

    void deleteGroup(Long groupId);

    List<SpecGroupResponse> listGroups(Long categoryId);

    SpecGroupResponse getGroup(Long groupId);

    // ==================== 规格参数 ====================

    SpecParamResponse createParam(CreateSpecParamRequest request);

    SpecParamResponse updateParam(UpdateSpecParamRequest request);

    void deleteParam(Long paramId);

    List<SpecParamResponse> listParams(Long groupId);

    SpecParamResponse getParam(Long paramId);

    // ==================== 聚合读 ====================

    /**
     * 按分类查询全部参数（跨组），可按 isSpec / isSearchable 过滤。
     * <p>
     * 用途：BFF 商品表单渲染、SKU 规格选择、搜索筛选栏。
     *
     * @param categoryId   叶子分类 ID，必填
     * @param isSpec       null=不限；true=仅规格参数；false=仅商品参数
     * @param isSearchable null=不限；true=仅可搜索参数
     */
    List<SpecParamResponse> listAllParamsByCategory(Long categoryId,
                                                    Boolean isSpec,
                                                    Boolean isSearchable);

}
