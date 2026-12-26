package com.juny.mall.product.infrastructure.cache;


import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.juny.mall.product.api.dto.comm.BrandDTO;
import com.juny.mall.product.api.dto.response.BrandNodeResponse;
import com.juny.mall.product.application.port.query.BrandQueryPort;
import com.juny.mall.product.infrastructure.persistence.mapper.BrandMapper;
import com.juny.mall.product.infrastructure.persistence.po.BrandPO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/**
 * 品牌读模型 Port 实现——Caffeine 本地缓存 + {@code t_brand} 回源。
 * <p>
 * 品牌是变更极低频的本地字典表，按规范缓存 30 分钟（端口台账约定）：
 * <ul>
 *   <li>{@code brandCache}：按 brandId 缓存单条 {@link BrandDTO}，供商品写路径校验；
 *       参数与旧 {@code BrandLocalAdapter} 保持一致（容量 2000、TTL 30 分钟）</li>
 *   <li>{@code brandListCache}：单键缓存品牌全量节点（含禁用），
 *       {@code includeDisabled=false} 时在内存过滤 {@code status=1}，不缓存两份</li>
 * </ul>
 * 实现类只做三件事：调 Mapper、翻译 PO→DTO、缓存；不承载业务规则。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BrandQueryPortImpl implements BrandQueryPort {

    private static final String ALL_KEY = "ALL";

    private final BrandMapper brandMapper;

    /** 单条品牌缓存（商品创建/编辑校验用）；loader 返回 null 时 Caffeine 不记录空值 */
    private final Cache<Long, BrandDTO> brandCache = Caffeine.newBuilder()
            .maximumSize(2000)
            .expireAfterWrite(Duration.ofMinutes(30))
            .build();

    /** 品牌全量列表缓存（单键），过滤禁用在查询时内存完成 */
    private final Cache<String, List<BrandNodeResponse>> brandListCache = Caffeine.newBuilder()
            .maximumSize(1)
            .expireAfterWrite(Duration.ofMinutes(30))
            .build();

    @Override
    public BrandDTO getById(Long brandId) {
        if (brandId == null) {
            return null;
        }
        return brandCache.get(brandId, this::loadBrandFromDb);
    }

    @Override
    public List<BrandNodeResponse> listAll(boolean includeDisabled) {
        List<BrandNodeResponse> all = brandListCache.get(ALL_KEY, key -> loadAllFromDb());
        if (includeDisabled) {
            return all;
        }
        // 缓存存全量（含禁用），只在返回前按开关过滤，避免维护两份缓存
        return all.stream()
                .filter(node -> node.status() != null && node.status() == 1)
                .toList();
    }

    private BrandDTO loadBrandFromDb(Long brandId) {
        BrandPO po = brandMapper.selectById(brandId);
        if (po == null || po.getStatus() == null || po.getStatus() == 0) {
            return null;
        }
        return new BrandDTO(po.getId(), po.getBrandName(), po.getLogo());
    }

    private List<BrandNodeResponse> loadAllFromDb() {
        // MP 按 BrandPO 映射生成显式列（非字面 SELECT *）；列裁剪在 toNode 翻译时完成，
        // 这里不使用 .select(SFunction...)——其在包装器构造期急切解析 lambda 元数据，
        // 会让无 MyBatis 引导的纯 Mockito 单测无法运行（与 CategoryQueryPortImpl 风格一致）。
        List<BrandPO> brands = brandMapper.selectList(
                Wrappers.<BrandPO>lambdaQuery()
                        .orderByAsc(BrandPO::getId));
        return brands.stream()
                .map(BrandQueryPortImpl::toNode)
                .toList();
    }

    private static BrandNodeResponse toNode(BrandPO po) {
        return new BrandNodeResponse(
                po.getId(), po.getBrandName(), po.getLogo(), po.getStatus());
    }

    /**
     * 失效单条品牌缓存与全量列表缓存——供未来品牌写接口在变更后调用。
     * 默认 30 分钟 TTL 是最终兜底。
     */
    public void evict(Long brandId) {
        if (brandId != null) {
            brandCache.invalidate(brandId);
        }
        brandListCache.invalidate(ALL_KEY);
    }

    /** 品牌批量变更后失效全部本地缓存。 */
    public void evictAll() {
        brandCache.invalidateAll();
        brandListCache.invalidateAll();
        log.info("brand cache evicted all");
    }
}
