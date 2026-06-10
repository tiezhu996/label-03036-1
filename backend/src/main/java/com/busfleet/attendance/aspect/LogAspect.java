package com.busfleet.attendance.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.stream.Collectors;

@Slf4j
@Aspect
@Component
public class LogAspect {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Pointcut("execution(* com.busfleet.attendance.controller..*.*(..))")
    public void controllerPointcut() {
    }

    @Around("controllerPointcut()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();

        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attributes != null ? attributes.getRequest() : null;

        String method = request != null ? request.getMethod() : "UNKNOWN";
        String uri = request != null ? request.getRequestURI() : "UNKNOWN";
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = joinPoint.getSignature().getName();

        String params = Arrays.stream(joinPoint.getArgs())
                .filter(arg -> !(arg instanceof MultipartFile))
                .filter(arg -> !(arg instanceof HttpServletRequest))
                .filter(arg -> !(arg instanceof HttpServletResponse))
                .map(arg -> {
                    try {
                        if (arg == null) return "null";
                        return objectMapper.writeValueAsString(arg);
                    } catch (Exception e) {
                        return arg != null ? arg.toString() : "null";
                    }
                })
                .collect(Collectors.joining(", "));

        log.info(">>> 请求开始: {} {} | {}.{} | 参数: {}", method, uri, className, methodName, params);

        Object result;
        try {
            result = joinPoint.proceed();
        } catch (Throwable e) {
            long costTime = System.currentTimeMillis() - startTime;
            log.error("<<< 请求异常: {} {} | 耗时: {}ms | 异常: {}", method, uri, costTime, e.getMessage());
            throw e;
        }

        long costTime = System.currentTimeMillis() - startTime;
        log.info("<<< 请求结束: {} {} | 耗时: {}ms", method, uri, costTime);

        return result;
    }
}
