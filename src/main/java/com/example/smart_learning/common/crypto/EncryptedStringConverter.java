package com.example.smart_learning.common.crypto;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * JPA 字段自动加解密：写入时明文 → AES-GCM 密文，读取时密文 → 明文。
 * 业务代码照常读写明文，数据库里只存密文。
 * 兼容历史明文数据：不符合密文格式的值按明文原样返回。
 */
@Converter
@Component
public class EncryptedStringConverter implements AttributeConverter<String, String> {

    private static final Logger log = LoggerFactory.getLogger(EncryptedStringConverter.class);
    /** SecretCipher 的输出格式：Base64Url(12 字节 IV) + "." + Base64Url(密文 + 16 字节认证标签) */
    private static final Pattern CIPHER_TEXT = Pattern.compile("^[A-Za-z0-9_-]{16}\\.[A-Za-z0-9_-]{22,}$");

    private final SecretCipher cipher;

    public EncryptedStringConverter(SecretCipher cipher) {
        this.cipher = cipher;
    }

    @Override
    public String convertToDatabaseColumn(String plain) {
        return plain == null ? null : cipher.encrypt(plain);
    }

    @Override
    public String convertToEntityAttribute(String stored) {
        if (stored == null || !CIPHER_TEXT.matcher(stored).matches()) {
            return stored; // 历史明文数据（或空值）：原样返回
        }
        try {
            return cipher.decrypt(stored);
        } catch (RuntimeException ex) {
            // 形似密文却解不开（例如密钥被更换）：保留原值并告警，避免整个查询失败
            log.warn("Decrypt column value failed, keep raw value: {}", ex.getMessage());
            return stored;
        }
    }
}
