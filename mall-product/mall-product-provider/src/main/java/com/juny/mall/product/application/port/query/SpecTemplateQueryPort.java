package com.juny.mall.product.application.port.query;


import com.juny.mall.product.api.dto.response.SpecGroupResponse;
import com.juny.mall.product.api.dto.response.SpecParamResponse;

import java.util.List;

/**
 * 规格模板读模型查询端口（CQRS 读侧）。
 * <p><b>契约约束</b>：
 * <ul>
 *   <li>只返回 DTO（{@link SpecGroupResponse}/{@link SpecParamResponse}/基础类型），
 *       <b>不加载聚合根</b>、不返回 PO</li>
 *   <li>实现直接查 Mapper 转 DTO，不经过 Repository，不依赖聚合模型</li>
 *   <li>只读——不放写操作（如 evict）</li>
 * </ul>
 * <p><b>跨聚合场景</b>：{@code Product} 应用层加载 {@code SpecTemplate} 聚合根做
 * {@code validateAttrs}/{@code validateSkuSpecs} 校验，走的是
 * {@code SpecTemplateRepository.findByCategoryId}，不走本端口。
 * 本端口只服务「展示/列表/表单渲染」等读模型需求。
 * <p>
 * Created by jun.Y on 2026/12/31
 */
public interface SpecTemplateQueryPort {

    /**
     * 按分类查规格组列表。排序：{@code sort DESC, id ASC}
     * （{@code sort} 越大越靠前，同 sort 按 id 稳定）。
     */
    List<SpecGroupResponse> listGroups(Long categoryId);

    /**
     * 按组查规格参数列表。排序：{@code sort DESC, id ASC}。
     */
    List<SpecParamResponse> listParams(Long groupId);

    /**
     * 按 groupId 查规格组 DTO；不存在返回 {@code null}。
     */
    SpecGroupResponse getGroupById(Long groupId);

    /**
     * 按 paramId 查规格参数 DTO；不存在返回 {@code null}。
     */
    SpecParamResponse getParamById(Long paramId);

    /**
     * 按 groupId 反查 categoryId（供应用层定位聚合）；不存在返回 {@code null}。
     * <p>仅查单字段，投影查询（不加载整行）。
     */
    Long findCategoryIdByGroupId(Long groupId);

    /**
     * 按 paramId 反查 categoryId；不存在返回 {@code null}。仅查单字段。
     */
    Long findCategoryIdByParamId(Long paramId);

    /**
     * 按分类查全部参数（跨组），支持按 {@code isSpec}/{@code isSearchable} 过滤。
     * 排序：{@code sort DESC, id ASC}。
     *
     * @param categoryId   叶子分类 ID，必填
     * @param isSpec       null=不限；true=仅规格参数；false=仅商品参数
     * @param isSearchable null=不限；true=仅可搜索参数
     */
    List<SpecParamResponse> listAllParamsByCategory(Long categoryId,
                                                    Boolean isSpec,
                                                    Boolean isSearchable);
}
