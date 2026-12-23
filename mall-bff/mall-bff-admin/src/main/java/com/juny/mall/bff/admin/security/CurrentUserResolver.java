package com.juny.mall.bff.admin.security;


import com.juny.mall.comm.api.CommonErrorCode;
import com.juny.mall.comm.exception.BizException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 *
 * Created by jun.Y on 2026/12/12
 */
@Component
public class CurrentUserResolver {

    public JwtUser getUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof JwtUser user)) {
            throw new BizException(CommonErrorCode.UNAUTHORIZED);
        }
        return user;
    }

    public Long getUserId() {
        return getUser().userId();
    }

    public String getUserName() {
        return getUser().userName();
    }
}
