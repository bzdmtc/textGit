package com.example.smart_learning.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标在请求 DTO 的字段（或 record 组件）上，表示该字段以 "ENC:" + 密文 的形式传输。
 * 由 DecryptRequestBodyAdvice 在 @Valid 校验之前解密，随后校验规则针对明文生效。
 * 不带 "ENC:" 前缀的值按明文放行（兼容旧版前端）。
 */
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface Decrypt {
}
