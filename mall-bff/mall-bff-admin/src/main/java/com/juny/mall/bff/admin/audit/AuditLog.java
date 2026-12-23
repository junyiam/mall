package com.juny.mall.bff.admin.audit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 审计注解，由 {@link AuditLogAspect} 环绕增强。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuditLog {
    String module();

    String action();

    /**
     * 业务 ID。支持 SpEL 表达式（如 {@code #request.productId()}），
     * 变量名与被拦截方法的参数名一致；不含 {@code #} 时按字面量记录。
     */
    String bizId() default "";
}
