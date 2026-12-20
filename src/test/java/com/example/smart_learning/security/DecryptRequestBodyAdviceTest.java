package com.example.smart_learning.security;

import com.example.smart_learning.auth.dto.RegisterRequest;
import com.example.smart_learning.auth.dto.SmsCodeRequest;
import com.example.smart_learning.common.crypto.SecretCipher;
import com.example.smart_learning.common.error.BusinessException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 验证 @Decrypt + RequestBodyAdvice 的"先解密、后校验"链路。 */
class DecryptRequestBodyAdviceTest {

    private final ObjectMapper mapper = JsonMapper.builder().build();
    private final SecretCipher cipher = new SecretCipher("unit-test-secret");
    private final DecryptRequestBodyAdvice advice = new DecryptRequestBodyAdvice(mapper, cipher);
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void supportsOnlyTypesWithDecryptField() {
        assertTrue(advice.supports(null, RegisterRequest.class, null));
        assertTrue(advice.supports(null, SmsCodeRequest.class, null));
        assertFalse(advice.supports(null, String.class, null));
    }

    @Test
    void decryptsCipherFieldBeforeValidation() {
        String encrypted = "ENC:" + cipher.encrypt("13800138000");
        String json = "{\"target\":\"" + encrypted + "\",\"code\":\"123456\"}";
        RegisterRequest raw = mapper.readValue(json, RegisterRequest.class);
        assertEquals(encrypted, raw.target()); // 反序列化后、解密前仍是密文

        RegisterRequest result = (RegisterRequest) advice.afterBodyRead(
                raw, null, null, RegisterRequest.class, null);
        assertEquals("13800138000", result.target()); // 解密后为明文
        assertTrue(validator.validate(result).isEmpty()); // @Valid 针对明文校验通过
    }

    @Test
    void plainValuePassesThroughForBackwardCompatibility() {
        RegisterRequest raw = new RegisterRequest("13800138000", "123456", null, null);
        RegisterRequest result = (RegisterRequest) advice.afterBodyRead(
                raw, null, null, RegisterRequest.class, null);
        assertEquals("13800138000", result.target());
    }

    @Test
    void rejectsBrokenCipherTextWithBadRequest() {
        RegisterRequest raw = new RegisterRequest("ENC:not-a-valid-cipher", "123456", null, null);
        BusinessException error = assertThrows(BusinessException.class,
                () -> advice.afterBodyRead(raw, null, null, RegisterRequest.class, null));
        assertEquals(10001, error.getCode());
    }
}
