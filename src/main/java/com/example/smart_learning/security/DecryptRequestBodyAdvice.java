package com.example.smart_learning.security;

import com.example.smart_learning.common.crypto.SecretCipher;
import com.example.smart_learning.common.error.BusinessException;
import com.example.smart_learning.common.error.ErrorCode;
import org.springframework.core.MethodParameter;
import org.springframework.core.ResolvableType;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdvice;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

/**
 * 在 @RequestBody 反序列化之后、@Valid 校验之前，把带 @Decrypt 标记的字段解密。
 * Spring MVC 的执行顺序：反序列化 → afterBodyRead（这里解密并返回新对象）→ @Valid 校验 → Controller。
 * 所以 "先解密、后校验" 天然成立；AOP 切面做不到这一点（切面执行时 @Valid 已经跑完了）。
 */
@RestControllerAdvice
public class DecryptRequestBodyAdvice implements RequestBodyAdvice {

    private static final String PREFIX = "ENC:";

    private final ObjectMapper objectMapper;
    private final SecretCipher cipher;

    public DecryptRequestBodyAdvice(ObjectMapper objectMapper, SecretCipher cipher) {
        this.objectMapper = objectMapper;
        this.cipher = cipher;
    }

    /** 只有目标类型里存在 @Decrypt 字段时才启用，避免无关请求也走一遍树转换 */
    @Override
    public boolean supports(MethodParameter methodParameter, Type targetType,
                            Class<? extends HttpMessageConverter<?>> converterType) {
        Class<?> raw = ResolvableType.forType(targetType).resolve();
        if (raw == null) {
            return false;
        }
        for (Field field : raw.getDeclaredFields()) {
            if (field.isAnnotationPresent(Decrypt.class)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public HttpInputMessage beforeBodyRead(HttpInputMessage inputMessage, MethodParameter parameter,
                                           Type targetType,
                                           Class<? extends HttpMessageConverter<?>> converterType) {
        return inputMessage; // 读取请求体之前不做处理
    }

    @Override
    public Object afterBodyRead(Object body, HttpInputMessage inputMessage, MethodParameter parameter,
                                Type targetType,
                                Class<? extends HttpMessageConverter<?>> converterType) {
        if (body == null) {
            return null;
        }
        try {
            // 项目 DTO 多为不可变的 record，不能直接改字段：
            // 用 Jackson 树改值，再重新构造对象；返回的新对象会交给后续的 @Valid 校验
            JsonNode tree = objectMapper.valueToTree(body);
            decryptNode(tree, targetType);
            Class<?> raw = ResolvableType.forType(targetType).resolve();
            return objectMapper.treeToValue(tree, raw);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            // 解密失败（密文损坏、密钥不对等）→ 400，由 GlobalExceptionHandler 统一返回
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请求参数解密失败");
        }
    }

    @Override
    public Object handleEmptyBody(Object body, HttpInputMessage inputMessage, MethodParameter parameter,
                                  Type targetType,
                                  Class<? extends HttpMessageConverter<?>> converterType) {
        return body; // 空请求体保持原样
    }

    /** 递归处理：数组 / 嵌套对象 */
    private void decryptNode(JsonNode node, Type type) {
        if (node == null || node.isNull() || type == null) {
            return;
        }
        if (node.isArray()) {
            // List<X> / X[]：拿到元素类型继续递归
            Type elementType = type instanceof ParameterizedType pt ? pt.getActualTypeArguments()[0] : type;
            for (JsonNode item : node) {
                decryptNode(item, elementType);
            }
            return;
        }
        if (!node.isObject()) {
            return;
        }
        Class<?> raw = ResolvableType.forType(type).resolve();
        if (raw == null) {
            return;
        }
        for (Field field : raw.getDeclaredFields()) {
            JsonNode child = node.get(field.getName());
            if (child == null || child.isNull()) {
                continue;
            }
            if (field.isAnnotationPresent(Decrypt.class) && child.isString()) {
                String value = child.asString();
                if (value.startsWith(PREFIX)) {
                    String plain = cipher.decrypt(value.substring(PREFIX.length()));
                    ((ObjectNode) node).put(field.getName(), plain);
                }
                // 没有 ENC: 前缀：按明文放行（兼容旧版前端）；想更严格可直接抛异常
            } else {
                decryptNode(child, field.getGenericType()); // 嵌套对象继续往里找
            }
        }
    }
}
