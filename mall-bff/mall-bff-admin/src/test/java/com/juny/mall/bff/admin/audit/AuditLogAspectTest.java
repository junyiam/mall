package com.juny.mall.bff.admin.audit;

import com.juny.mall.bff.admin.dto.request.AdminCreateProductRequest;
import com.juny.mall.bff.admin.security.CurrentUserResolver;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.Test;

import java.lang.annotation.Annotation;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * AuditLogAspect 的 bizId SpEL 解析单元测试。
 * Created by jun.Y on 2026/12/14
 */
class AuditLogAspectTest {

    private final CurrentUserResolver currentUserResolver = mock(CurrentUserResolver.class);
    private final AuditLogAspect aspect = new AuditLogAspect(currentUserResolver);

    @Test
    void resolveSpelBizIdFromNamedArgument() {
        AdminCreateProductRequest request = new AdminCreateProductRequest(
                "测试手机", 1L, 1L, List.of(), null);
        ProceedingJoinPoint pjp = mockJoinPoint(
                new String[]{"request"}, new Object[]{request});

        String bizId = aspect.resolveBizId(auditLog("#request.productName()"), pjp);

        assertEquals("测试手机", bizId);
    }

    @Test
    void literalBizIdReturnedAsIs() {
        ProceedingJoinPoint pjp = mockJoinPoint(new String[]{"id"}, new Object[]{42L});

        String bizId = aspect.resolveBizId(auditLog("ORDER-1001"), pjp);

        assertEquals("ORDER-1001", bizId);
    }

    @Test
    void blankBizIdReturnsEmptyString() {
        ProceedingJoinPoint pjp = mockJoinPoint(new String[]{"id"}, new Object[]{42L});

        assertEquals("", aspect.resolveBizId(auditLog(""), pjp));
    }

    @Test
    void invalidSpelFallsBackToRawExpression() {
        ProceedingJoinPoint pjp = mockJoinPoint(
                new String[]{"request"}, new Object[]{new Object()});

        String bizId = aspect.resolveBizId(auditLog("#request.nonExistent()"), pjp);

        assertEquals("#request.nonExistent()", bizId);
    }

    private ProceedingJoinPoint mockJoinPoint(String[] names, Object[] args) {
        MethodSignature signature = mock(MethodSignature.class);
        when(signature.getParameterNames()).thenReturn(names);
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        when(pjp.getSignature()).thenReturn(signature);
        when(pjp.getArgs()).thenReturn(args);
        return pjp;
    }

    private AuditLog auditLog(String bizId) {
        return new AuditLog() {
            @Override
            public Class<? extends Annotation> annotationType() {
                return AuditLog.class;
            }

            @Override
            public String module() {
                return "PRODUCT";
            }

            @Override
            public String action() {
                return "CREATE";
            }

            @Override
            public String bizId() {
                return bizId;
            }
        };
    }
}
