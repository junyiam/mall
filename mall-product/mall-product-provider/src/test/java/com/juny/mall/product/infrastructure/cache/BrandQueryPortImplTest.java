package com.juny.mall.product.infrastructure.cache;

import com.juny.mall.product.api.dto.response.BrandNodeResponse;
import com.juny.mall.product.infrastructure.persistence.mapper.BrandMapper;
import com.juny.mall.product.infrastructure.persistence.po.BrandPO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * {@link BrandQueryPortImpl} 单元测试。
 * <p>
 * 重点回归规范 6.3：缓存存全量（含禁用），{@code includeDisabled=false}
 * 时在内存过滤 {@code status=1}，且启用/禁用不缓存两份。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
@ExtendWith(MockitoExtension.class)
class BrandQueryPortImplTest {

    @Mock
    private BrandMapper brandMapper;

    private BrandPO brand(long id, String name, int status) {
        BrandPO po = new BrandPO();
        po.setId(id);
        po.setBrandName(name);
        po.setStatus(status);
        return po;
    }

    @Test
    void listAll_filtersDisabled_whenIncludeDisabledFalse() {
        when(brandMapper.selectList(any())).thenReturn(List.of(
                brand(1L, "Apple", 1),
                brand(2L, "停用品牌", 0)));
        BrandQueryPortImpl port = new BrandQueryPortImpl(brandMapper);

        // 首次查询回源并缓存全量；false 只返回启用品牌
        List<BrandNodeResponse> enabledOnly = port.listAll(false);
        assertThat(enabledOnly).hasSize(1);
        assertThat(enabledOnly.getFirst().brandId()).isEqualTo(1L);
        assertThat(enabledOnly.getFirst().brandName()).isEqualTo("Apple");

        // true 复用同一份全量缓存，返回含禁用的 2 条（不缓存第二份）
        List<BrandNodeResponse> all = port.listAll(true);
        assertThat(all).hasSize(2);
        assertThat(all).extracting(BrandNodeResponse::status).containsExactly(1, 0);
    }

    @Test
    void getById_returnsNull_forDisabledBrandOrNullId() {
        when(brandMapper.selectById(9L)).thenReturn(brand(9L, "禁用品牌", 0));
        BrandQueryPortImpl port = new BrandQueryPortImpl(brandMapper);

        assertThat(port.getById(9L)).isNull();
        assertThat(port.getById(null)).isNull();
    }
}
