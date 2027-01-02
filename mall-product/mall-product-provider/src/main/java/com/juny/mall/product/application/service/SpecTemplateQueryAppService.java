package com.juny.mall.product.application.service;

import com.juny.mall.product.api.dto.response.SpecGroupResponse;
import com.juny.mall.product.api.dto.response.SpecParamResponse;
import com.juny.mall.product.application.port.query.SpecTemplateQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 规格模板查询用例（读操作）。
 * <p>
 * <b>只走 QueryPort (CQRS 读侧)</b>。
 * <p>
 * 不写业务判断、不做异常转换——查询返回 null 时由调用方处理
 * （Facade 的 {@code execute}或应用服务按需判断）。
 * <p>
 * Created by jun.Y on 2027/1/1
 */
@Service
@RequiredArgsConstructor
public class SpecTemplateQueryAppService {

    private final SpecTemplateQueryPort queryPort;

    public List<SpecGroupResponse> listGroups(Long categoryId) {
        return queryPort.listGroups(categoryId);
    }

    public List<SpecParamResponse> listParams(Long groupId) {
        return queryPort.listParams(groupId);
    }

    public SpecGroupResponse getGroupById(Long groupId) {
        return queryPort.getGroupById(groupId);
    }

    public SpecParamResponse getParamById(Long paramId) {
        return queryPort.getParamById(paramId);
    }

    /**
     * 按分类查全部参数（跨组），可按 isSpec / isSearchable 过滤。
     *
     * @param categoryId   叶子分类 ID，必填
     * @param isSpec       null=不限；true=仅规格参数；false=仅商品参数
     * @param isSearchable null=不限；true=仅可搜索参数
     */
    public List<SpecParamResponse> listAllParamsByCategory(Long categoryId,
                                                           Boolean isSpec,
                                                           Boolean isSearchable) {
        if (categoryId == null) {
            return List.of();
        }
        return queryPort.listAllParamsByCategory(categoryId, isSpec, isSearchable);
    }
}
