package com.juny.mall.bff.admin.exception;


import com.juny.mall.comm.api.ApiResponse;
import com.juny.mall.comm.api.CommonErrorCode;
import com.juny.mall.comm.api.ErrorCode;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.stream.Collectors;

/**
 *
 * Created by jun.Y on 2026/12/12
 */
@Slf4j
@RestControllerAdvice
public class AdminExceptionHandler {

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResponse<Void>> handleBiz(BizException e) {
        ErrorCode code = e.getErrorCode();
        if (code.getLogLevel() == ErrorCode.LogLevel.WARN) {
            log.warn("biz error, code={}, msg={}", code.getCode(), code.getMessage());
        } else {
            log.error("biz error, code={}", code.getCode(), e);
        }
        return ResponseEntity.status(code.getHttpStatus())
                .body(ApiResponse.fail(code));
    }

    @ExceptionHandler(SystemException.class)
    public ResponseEntity<ApiResponse<Void>> handleSystem(SystemException e) {
        ErrorCode code = e.getErrorCode();
        log.error("system error, code={}", code.getCode(), e);
        return ResponseEntity.status(code.getHttpStatus())
                .body(ApiResponse.fail(code));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(
            MethodArgumentNotValidException e) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining("; "));
        log.warn("validation failed: {}", detail);
        return ResponseEntity.status(CommonErrorCode.PARAM_INVALID.getHttpStatus())
                .body(ApiResponse.fail(CommonErrorCode.PARAM_INVALID));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException e) {
        return ResponseEntity.status(CommonErrorCode.FORBIDDEN.getHttpStatus())
                .body(ApiResponse.fail(CommonErrorCode.FORBIDDEN));
    }

    /**
     * 上传文件超过 spring.servlet.multipart 限制（当前单文件 5MB）。
     * 必须在进入 Controller 前解析 multipart 时处理，否则会落入兜底 500。
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleUploadSizeExceeded(
            MaxUploadSizeExceededException e) {
        log.warn("upload rejected: multipart size limit exceeded: {}", e.getMessage());
        return ResponseEntity.status(CommonErrorCode.PARAM_INVALID.getHttpStatus())
                .body(ApiResponse.fail(CommonErrorCode.PARAM_INVALID));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnknown(Exception e) {
        log.error("unexpected error", e);
        return ResponseEntity.status(CommonErrorCode.SYSTEM_ERROR.getHttpStatus())
                .body(ApiResponse.fail(CommonErrorCode.SYSTEM_ERROR));
    }
}
