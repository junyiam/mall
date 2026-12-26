package com.juny.mall.product.application.service;

import com.juny.mall.comm.exception.BizException;
import com.juny.mall.product.api.dto.request.ListCategoriesRequest;
import com.juny.mall.product.api.dto.response.CategoryNodeResponse;
import com.juny.mall.product.application.port.CategoryQueryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * {@link CategoryQueryAppService} 单元测试。
 * <p>
 * 重点回归：契约约定 {@code parentId=0} 查询一级类目（BFF 不传 parentId 时
 * 也会补 0），参数校验不得把 0 当成非法 ID 拒绝。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
@ExtendWith(MockitoExtension.class)
class CategoryQueryAppServiceTest {

    @Mock
    private CategoryQueryPort categoryQueryPort;

    private CategoryQueryAppService service() {
        return new CategoryQueryAppService(categoryQueryPort);
    }

    private CategoryNodeResponse node(long categoryId, long parentId, int status) {
        return new CategoryNodeResponse(
                categoryId, parentId, "类目" + categoryId, 1, "1", null, 100, status);
    }

    @Test
    void rootParentIdZero_shouldQueryFirstLevelCategories() {
        // parentId=0 是一级类目的根 parent_id，必须放行并委派给端口
        when(categoryQueryPort.listByParentId(eq(0L), anyBoolean()))
                .thenReturn(List.of(node(1L, 0L, 1), node(2L, 0L, 1)));

        List<CategoryNodeResponse> result =
                service().listCategories(new ListCategoriesRequest(0L, true));

        assertThat(result).hasSize(2);
        assertThat(result).allMatch(n -> n.parentId() == 0L);
    }

    @Test
    void negativeParentId_shouldReject() {
        assertThatThrownBy(() ->
                service().listCategories(new ListCategoriesRequest(-1L, true)))
                .isInstanceOf(BizException.class);
    }

    @Test
    void nullParentId_shouldReject() {
        assertThatThrownBy(() ->
                service().listCategories(new ListCategoriesRequest(null, true)))
                .isInstanceOf(BizException.class);
    }

    @Test
    void includeDisabledFalse_shouldPassFlagToPort() {
        when(categoryQueryPort.listByParentId(11L, false))
                .thenReturn(List.of(node(111L, 11L, 1)));

        List<CategoryNodeResponse> result =
                service().listCategories(new ListCategoriesRequest(11L, false));

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().categoryId()).isEqualTo(111L);
    }
}
