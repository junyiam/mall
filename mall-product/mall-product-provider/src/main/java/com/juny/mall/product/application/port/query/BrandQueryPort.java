package com.juny.mall.product.application.port.query;


import com.juny.mall.product.api.dto.comm.BrandDTO;
import com.juny.mall.product.api.dto.response.BrandNodeResponse;

import java.util.List;

/**
 * 品牌读模型 Port（本地字典表查询）。
 * <p>
 * 按《读模型 Port 规范》：接口位于 {@code application/port/query/}，
 * 方法签名只出现契约 DTO/JDK 类型，不出现 {@code BrandPO}/{@code Mapper}；
 * 只读、不标事务、数据不存在返回 {@code null}/空集合，不抛业务异常。
 * <p>
 * 合并了旧 {@code application.port.BrandPort} 的单条校验能力与新增的
 * 不分页列表查询——读写不混合，本端口全部为读方法。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
public interface BrandQueryPort {

    /**
     * 按 ID 查询品牌（商品创建/编辑时的品牌存在性与名称快照校验用）。
     *
     * @return 品牌公共 DTO；品牌不存在或已禁用（status=0）时返回 {@code null}
     */
    BrandDTO getById(Long brandId);

    /**
     * 查询全部品牌（不分页）。
     *
     * @param includeDisabled true=包含禁用品牌（后台默认）；false=只返回启用品牌
     * @return 品牌节点列表，按 brandId 升序；无数据时返回 {@link List#of()}，不返回 null
     */
    List<BrandNodeResponse> listAll(boolean includeDisabled);
}
