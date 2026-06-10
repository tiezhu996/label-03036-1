package com.busfleet.attendance.interceptor;

import com.busfleet.attendance.entity.Account;
import com.busfleet.attendance.exception.ForbiddenException;
import com.busfleet.attendance.exception.UnauthorizedException;
import com.busfleet.attendance.util.SessionUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        Account account = SessionUtil.getCurrentUser(request);
        if (account == null) {
            throw new UnauthorizedException("请先登录");
        }

        return true;
    }
}
