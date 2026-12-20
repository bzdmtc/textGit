package com.example.smart_learning.config;

import com.example.smart_learning.common.crypto.SecretCipher;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.PropertySource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 启动时解密配置文件中形如 ENC(密文) 的敏感配置（yml / properties 均可）。
 * 密文由 scripts/encrypt-config.mjs 生成（AES-256-GCM，与 SecretCipher 同一格式）。
 *
 * 主密钥来源（按优先级）：
 *   1. 环境变量 CONFIG_MASTER_KEY
 *   2. 项目根目录下的 config-master.key（已加入 .gitignore，不随仓库提交）
 *
 * 支持两种写法：
 *   password: ENC(密文)
 *   password: ${DB_MASTER_PASSWORD:ENC(密文)}   —— 设置了环境变量时直接用环境变量，无需主密钥
 */
public class EncryptedPropertyPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String ENV_KEY = "CONFIG_MASTER_KEY";
    private static final Path KEY_FILE = Path.of("config-master.key");
    private static final Pattern ENC_PATTERN = Pattern.compile("ENC\\(([A-Za-z0-9_.\\-]+)\\)");

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        // 用 environment.getProperty 读取（会先做占位符解析）：环境变量已覆盖的 ${VAR:ENC(...)} 不会再要求主密钥
        Map<String, String> encryptedValues = new HashMap<>();
        for (PropertySource<?> source : environment.getPropertySources()) {
            if (!(source instanceof EnumerablePropertySource<?> enumerable)) {
                continue;
            }
            for (String name : enumerable.getPropertyNames()) {
                if (encryptedValues.containsKey(name)) {
                    continue;
                }
                Object resolved = environment.getProperty(name);
                if (resolved instanceof String text && text.contains("ENC(")) {
                    encryptedValues.put(name, text);
                }
            }
        }
        if (encryptedValues.isEmpty()) {
            return;
        }

        String masterKey = resolveMasterKey();
        if (masterKey == null) {
            throw new IllegalStateException("发现加密配置 ENC(...)（涉及键：" + encryptedValues.keySet()
                    + "），但未找到主密钥：请设置环境变量 " + ENV_KEY + " 或在项目根目录创建 " + KEY_FILE);
        }

        SecretCipher cipher = new SecretCipher(masterKey);
        Map<String, Object> decrypted = new HashMap<>();
        for (Map.Entry<String, String> entry : encryptedValues.entrySet()) {
            Matcher matcher = ENC_PATTERN.matcher(entry.getValue());
            StringBuilder result = new StringBuilder();
            boolean replaced = false;
            while (matcher.find()) {
                matcher.appendReplacement(result, Matcher.quoteReplacement(cipher.decrypt(matcher.group(1))));
                replaced = true;
            }
            matcher.appendTail(result);
            if (replaced) {
                decrypted.put(entry.getKey(), result.toString());
            }
        }
        if (!decrypted.isEmpty()) {
            // addFirst：解密后的值优先级最高，覆盖原始 ENC(...) 字符串
            environment.getPropertySources().addFirst(new MapPropertySource("encryptedConfig", decrypted));
        }
    }

    private String resolveMasterKey() {
        String fromEnv = System.getenv(ENV_KEY);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv.trim();
        }
        if (Files.isRegularFile(KEY_FILE)) {
            try {
                String key = Files.readString(KEY_FILE, StandardCharsets.UTF_8).trim();
                if (!key.isEmpty()) {
                    return key;
                }
            } catch (IOException ex) {
                throw new IllegalStateException("读取主密钥文件失败: " + KEY_FILE.toAbsolutePath(), ex);
            }
        }
        return null;
    }

    @Override
    public int getOrder() {
        // 在 application.yml、application-local.yml 等所有配置加载完成之后执行
        return Ordered.LOWEST_PRECEDENCE;
    }
}
