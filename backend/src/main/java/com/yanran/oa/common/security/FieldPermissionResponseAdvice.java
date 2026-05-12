package com.yanran.oa.common.security;

import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.util.List;

@RestControllerAdvice
public class FieldPermissionResponseAdvice implements ResponseBodyAdvice<Object> {
    private final FieldPermissionSupportService fieldPermissionSupportService;

    public FieldPermissionResponseAdvice(FieldPermissionSupportService fieldPermissionSupportService) {
        this.fieldPermissionSupportService = fieldPermissionSupportService;
    }

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return returnType.hasMethodAnnotation(FieldPermissionResponse.class);
    }

    @Override
    public Object beforeBodyWrite(
            Object body,
            MethodParameter returnType,
            MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType,
            ServerHttpRequest request,
            ServerHttpResponse response
    ) {
        FieldPermissionResponse annotation = returnType.getMethodAnnotation(FieldPermissionResponse.class);
        if (annotation == null) {
            return body;
        }
        return fieldPermissionSupportService.filterResponse(List.of(annotation.value()), body);
    }
}
