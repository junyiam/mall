package com.juny.mall.product.application.service;


import com.juny.mall.comm.exception.BizException;
import com.juny.mall.product.api.dto.request.ListCategoriesRequest;
import com.juny.mall.product.api.dto.response.CategoryNodeResponse;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.application.port.CategoryQueryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 类目查询用例。
 * <p>
 * 类目树查询是"读多写少"场景——由 {@link CategoryQueryPort} 的 Caffeine
 * 本地缓存承载。应用服务只做参数校验和委派，不承载业务规则。
 * <p>
 * <b>参数校验</b>：
 * <ul>
 *   <li>{@code parentId} 不能为 null 且不能为负数；<b>{@code 0} 是合法值</b>，
 *       表示查询一级类目（t_category 一级类目的 parent_id=0），不得按"正数 ID"误杀</li>
 *   <li>{@code includeDisabled} 为 null 时默认 false（只看启用类目）</li>
 * </ul>
 * 不校验 {@code parentId} 是否存在——{@code listByParentId} 对不存在的
 * parentId 返回空列表，由调用方（前端）根据空列表处理"该分类下无子类目"。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryQueryAppService {

    private final CategoryQueryPort categoryQueryPort;

    /**
     * 查询某类目下的子类目列表
     *
     * @param request parentId + includeDisabled
     * @return 子类目列表，按 sort DESC, categoryId ASC 排序
     */
    public List<CategoryNodeResponse> listCategories(ListCategoriesRequest request) {
        Long parentId = request.parentId();
        // 注意：parentId=0 表示一级类目根节点，是契约明确允许的值；
        // 这里只能拦截 null 与负数，不能写成 parentId <= 0
        if (parentId == null || parentId < 0) {
            throw new BizException(ProductErrorCode.PRODUCT_PARAM_INVALID);
        }
        boolean includeDisabled = Boolean.TRUE.equals(request.includeDisabled());

        List<CategoryNodeResponse> nodes =
                categoryQueryPort.listByParentId(request.parentId(), includeDisabled);

        log.info("category list queried, parentId={}, includeDisabled={}, count={}",
                parentId, includeDisabled, nodes.size());
        return nodes;
    }
}
