package com.juny.mall.inventory.provider.exception;


import com.juny.mall.comm.api.ApiResponse;
import com.juny.mall.comm.api.CommonErrorCode;
import com.juny.mall.comm.api.ErrorCode;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 *
 * Created by jun.Y on 2026/12/18
 */
@Slf4j
@RestControllerAdvice
public class InventoryExceptionHandler {

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResponse<Void>> handleBiz(BizException e) {
        ErrorCode code = e.getErrorCode();
        log.warn("inventory biz error, code={}, msg={}",
                code.getCode(), e.getMessage());
        return ResponseEntity.status(code.getHttpStatus())
                .body(ApiResponse.fail(code));
    }

    @ExceptionHandler(SystemException.class)
    public ResponseEntity<ApiResponse<Void>> handleSystem(SystemException e) {
        ErrorCode code = e.getErrorCode();
        log.error("inventory system error, code={}", code.getCode(), e);
        return ResponseEntity.status(code.getHttpStatus())
                .body(ApiResponse.fail(code));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(
            MethodArgumentNotValidException e) {
        log.warn("validation failed: {}", e.getMessage());
        return ResponseEntity.status(CommonErrorCode.PARAM_INVALID.getHttpStatus())
                .body(ApiResponse.fail(CommonErrorCode.PARAM_INVALID));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnknown(Exception e) {
        log.error("unexpected error in inventory service", e);
        return ResponseEntity.status(CommonErrorCode.SYSTEM_ERROR.getHttpStatus())
                .body(ApiResponse.fail(CommonErrorCode.SYSTEM_ERROR));
    }
}