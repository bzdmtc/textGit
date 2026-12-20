package com.example.smart_learning.common.crypto;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;

/**
 * 加密字段的盲索引（blind index）：把手机号/邮箱映射成确定性的 HMAC-SHA256 摘要，
 * 解决 AES-GCM 随机 IV 导致密文列无法做等值查询的问题。
 * 密钥由与 SecretCipher 相同的密钥源派生，并用 phone:/email: 域前缀隔离，避免两类字段撞出相同摘要。
 */
@Component
public class ContactHashService {

    private static final String PHONE_DOMAIN = "phone:";
    private static final String EMAIL_DOMAIN = "email:";

    private final byte[] key;

    public ContactHashService(@Value("${app.ai.encrypt-secret:${app.jwt.secret:}}") String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("app.ai.encrypt-secret / app.jwt.secret 不能为空");
        }
        try {
            // 从同一主密钥派生独立的盲索引密钥，不与 AES 密钥直接混用
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            this.key = digest.digest(("blind-index:" + secret).getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new IllegalStateException("初始化盲索引密钥失败", ex);
        }
    }

    public String phoneHash(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        return hmacHex(PHONE_DOMAIN + phone.trim());
    }

    public String emailHash(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        // 原数据库列排序规则大小写不敏感，改为哈希匹配后统一转小写保持一致
        return hmacHex(EMAIL_DOMAIN + email.trim().toLowerCase(Locale.ROOT));
    }

    private String hmacHex(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("计算盲索引失败", ex);
        }
    }
}
