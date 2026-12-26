package com.juny.mall.product.application.port;


import com.juny.mall.product.api.dto.comm.CategoryDTO;
import com.juny.mall.product.api.dto.response.CategoryNodeResponse;

import java.util.List;

/**
 * 类目查询端口——读模型端口。
 * <p>
 * 类目是本地广播表（{@code t_category}），不走 RPC。
 * <b>读写分离</b>：李端口只饮食读方法 ——类目的 CRUD 由独立的
 * {@code CategoryAdminService} 直接操作 Mapper.
 * <b>两类读能力</b>：
 * <ul>
 *     <li>{@link #getById} —— 商品创建/更新时校验类目存在性</li>
 *     <li>{@link #listByParentId} —— 后台/前台按层级查询类目树</li
 * </ul>
 * <b>缓存</b>：实现类使用 Caffeine 本地缓存——类目变更频率极低、
 * 读频率高。按 parentId 分组缓存子列表，按 categoryId 缓存单条
 * <p>
 * Created by jun.Y on 2026/12/10
 */
public interface CategoryQueryPort {

    /**
     * 按 ID 查询类目（校验用）。
     * 返回 null 表示类目不存在或禁用。
     */
    CategoryDTO getById(Long categoryId);

    /**
     * 查询某父类目下的直接子类目列表。
     * 按 {@code sort DESC, categoryId ASC} 排序。
     *
     * @param parentId        父类目ID，0 表示查询一级类目
     * @param includeDisabled 是否包含禁用类目（后台管理员 true，C 端 false）
     * @return 子类目列表，parentId 不存在或无子类目时返回空列表
     */
    List<CategoryNodeResponse> listByParentId(Long parentId, boolean includeDisabled);
}
