package com.juny.mall.bff.admin.exception;

import com.juny.mall.bff.admin.dto.request.AdminListCategoriesRequest;
import com.juny.mall.comm.api.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link AdminExceptionHandler} 参数校验异常映射测试。
 * <p>
 * 重点回归：GET 查询参数绑定到 record 后的约束失败抛 {@link BindException}
 * （而非 {@code @RequestBody} 的 MethodArgumentNotValidException），
 * 也必须映射为 400 / {@code 100400}，不能落入兜底 500。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
class AdminExceptionHandlerValidationTest {

    private final AdminExceptionHandler handler = new AdminExceptionHandler();

    @Test
    void bindException_fromQueryParamValidation_returnsParamInvalid400() {
        // parentId=-1 违反 AdminListCategoriesRequest 上的 @Min(0)
        AdminListCategoriesRequest target = new AdminListCategoriesRequest(-1L, null);
        BindException ex = new BindException(target, "adminListCategoriesRequest");
        ex.addError(new FieldError(
                "adminListCategoriesRequest", "parentId", "父类目ID必须为非负数"));

        ResponseEntity<ApiResponse<Void>> response = handler.handleValidation(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("100400");
    }
}
