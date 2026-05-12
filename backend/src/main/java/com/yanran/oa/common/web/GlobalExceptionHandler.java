package com.yanran.oa.common.web;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.Optional;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Map<String, Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        return fail(resolveFieldMessage(ex.getBindingResult().getFieldError(), "请求参数校验失败"));
    }

    @ExceptionHandler(BindException.class)
    public Map<String, Object> handleBindException(BindException ex) {
        return fail(resolveFieldMessage(ex.getBindingResult().getFieldError(), "请求参数校验失败"));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public Map<String, Object> handleConstraintViolation(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations()
                .stream()
                .findFirst()
                .map(ConstraintViolation::getMessage)
                .filter(item -> item != null && !item.isBlank())
                .orElse("请求参数校验失败");
        return fail(message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Map<String, Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex) {
        return fail("请求体格式不正确");
    }

    private String resolveFieldMessage(FieldError fieldError, String fallback) {
        return Optional.ofNullable(fieldError)
                .map(FieldError::getDefaultMessage)
                .filter(item -> item != null && !item.isBlank())
                .orElse(fallback);
    }

    private Map<String, Object> fail(String msg) {
        return Map.of("code", 400, "msg", msg, "data", Map.of());
    }
}
