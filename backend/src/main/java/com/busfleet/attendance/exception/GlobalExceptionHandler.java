package com.busfleet.attendance.exception;

import com.alibaba.excel.exception.ExcelDataConvertException;
import com.busfleet.attendance.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ValidationException.class)
    public Result<Void> handleValidation(ValidationException e) {
        log.warn("参数校验异常: {}", e.getMessage());
        return Result.fail(400, e.getMessage());
    }

    @ExceptionHandler(UnauthorizedException.class)
    public Result<Void> handleUnauthorized(UnauthorizedException e) {
        log.warn("未授权访问: {}", e.getMessage());
        return Result.fail(401, e.getMessage());
    }

    @ExceptionHandler(ForbiddenException.class)
    public Result<Void> handleForbidden(ForbiddenException e) {
        log.warn("无权限访问: {}", e.getMessage());
        return Result.fail(403, e.getMessage());
    }

    @ExceptionHandler(NotFoundException.class)
    public Result<Void> handleNotFound(NotFoundException e) {
        log.warn("资源不存在: {}", e.getMessage());
        return Result.fail(404, e.getMessage());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public Result<Void> handleNoResourceFound(NoResourceFoundException e) {
        log.debug("静态资源不存在: {}", e.getResourcePath());
        return Result.fail(404, "资源不存在");
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public Result<Void> handleNoHandlerFound(NoHandlerFoundException e) {
        log.debug("接口不存在: {} {}", e.getHttpMethod(), e.getRequestURL());
        return Result.fail(404, "接口不存在");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleMethodArgumentNotValid(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        log.warn("参数校验失败: {}", message);
        return Result.fail(400, message);
    }

    @ExceptionHandler(BindException.class)
    public Result<Void> handleBindException(BindException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        log.warn("参数绑定失败: {}", message);
        return Result.fail(400, message);
    }

    @ExceptionHandler(ExcelDataConvertException.class)
    public Result<Void> handleExcelDataConvert(ExcelDataConvertException e) {
        String fieldName = e.getExcelContentProperty() != null && e.getExcelContentProperty().getField() != null 
                ? e.getExcelContentProperty().getField().getName() : "未知字段";
        int rowIndex = e.getRowIndex() != null ? e.getRowIndex() + 1 : 0;
        int colIndex = e.getColumnIndex() != null ? e.getColumnIndex() + 1 : 0;
        String message = String.format("Excel导入失败: 第%d行第%d列(%s)数据格式错误，请检查日期格式是否为yyyy-MM-dd", 
                rowIndex, colIndex, fieldName);
        log.warn("Excel数据转换异常: {}", message);
        return Result.fail(400, message);
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("系统异常", e);
        return Result.fail(500, "系统内部错误");
    }
}
