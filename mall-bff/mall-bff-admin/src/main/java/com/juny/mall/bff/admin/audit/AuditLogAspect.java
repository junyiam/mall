package com.juny.mall.bff.admin.audit;


import com.juny.mall.bff.admin.security.CurrentUserResolver;
import com.juny.mall.comm.auth.AuthConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.MDC;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

/**
 * 审计切面：记录模块、动作、业务 ID、操作人、成败与耗时。
 * <p>
 * {@link AuditLog#bizId()} 支持 SpEL（如 {@code #request.productId()}），
 * 按方法参数名绑定上下文变量；不含 {@code #} 时按字面量处理。
 * Created by jun.Y on 2026/12/14
 */
@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class AuditLogAspect {

    private static final ExpressionParser PARSER = new SpelExpressionParser();

    private final CurrentUserResolver currentUserResolver;

    @Around("@annotation(auditLog)")
    public Object around(ProceedingJoinPoint pjp, AuditLog auditLog) throws Throwable {
        long start = System.currentTimeMillis();
        boolean success = false;
        String errorMsg = null;
        try {
            Object result = pjp.proceed();
            success = true;
            return result;
        } catch (Throwable t) {
            errorMsg = t.getMessage();
            throw t;
        } finally {
            long cost = System.currentTimeMillis() - start;
            writeAudit(auditLog, pjp, resolveOperatorId(),
                    success, errorMsg, cost, MDC.get(AuthConstants.MDC_TRACE_ID));
        }
    }

    protected void writeAudit(AuditLog auditLog, ProceedingJoinPoint pjp, Long operatorId,
                              boolean success, String errorMsg,
                              long costMs, String traceId) {

        // 生产环境写入独立 audit-service 或 audit 表， 此处只落日志供采集
        log.info("audit module={}, action={}, bizId={}, operator={}, success={}, cost={}ms, traceId={}, error={}",
                auditLog.module(), auditLog.action(), resolveBizId(auditLog, pjp),
                operatorId, success, costMs, traceId, errorMsg);
    }

    /**
     * 审计属于旁路逻辑，任何情况下都不能因取不到操作人而掩盖业务异常。
     */
    private Long resolveOperatorId() {
        try {
            return currentUserResolver.getUserId();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 解析 bizId：含 {@code #} 时按 SpEL 求值（变量名为方法参数名），
     * 否则按字面量返回；求值失败回退原始表达式并告警，不阻断业务。
     */
    String resolveBizId(AuditLog auditLog, ProceedingJoinPoint pjp) {
        String raw = auditLog.bizId();
        if (raw == null || raw.isBlank()) {
            return "";
        }
        if (!raw.contains("#")) {
            return raw;
        }
        try {
            MethodSignature signature = (MethodSignature) pjp.getSignature();
            StandardEvaluationContext context = new StandardEvaluationContext();
            String[] names = signature.getParameterNames();
            Object[] args = pjp.getArgs();
            if (names != null) {
                for (int i = 0; i < names.length && i < args.length; i++) {
                    context.setVariable(names[i], args[i]);
                }
            }
            Object value = PARSER.parseExpression(raw).getValue(context);
            return value == null ? "" : value.toString();
        } catch (Exception e) {
            log.warn("audit bizId SpEL 求值失败，回退原始表达式, expr={}", raw, e);
            return raw;
        }
    }
}
