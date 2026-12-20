package com.example.smart_learning.chat.service;

import com.example.smart_learning.chat.dto.LlmDtos;
import com.example.smart_learning.chat.entity.LlmSetting;
import com.example.smart_learning.chat.repository.LlmSettingRepository;
import com.example.smart_learning.common.crypto.SecretCipher;
import com.example.smart_learning.common.datasource.Master;
import com.example.smart_learning.common.error.BusinessException;
import com.example.smart_learning.common.error.ErrorCode;
import com.example.smart_learning.security.SecurityUtils;
import com.example.smart_learning.security.UrlSafety;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * 模型设置：数据库配置优先，未配置时回退到 application.yml / 环境变量。
 * API Key 只以密文落库，接口只返回掩码。
 */
@Service
@Master
public class LlmSettingsService {

    private static final Logger log = LoggerFactory.getLogger(LlmSettingsService.class);
    private static final long SETTING_ID = 1L;

    private final LlmSettingRepository repository;
    private final SecretCipher cipher;
    private final LlmClient llmClient;

    @Value("${app.ai.base-url:https://api.deepseek.com}")
    private String defaultBaseUrl;

    @Value("${app.ai.api-key:}")
    private String defaultApiKey;

    @Value("${app.ai.model:deepseek-chat}")
    private String defaultModel;

    @Value("${app.ai.timeout-seconds:30}")
    private int defaultTimeoutSeconds;

    @Value("${app.ai.max-tokens:800}")
    private int defaultMaxTokens;

    @Value("${app.ai.temperature:0.3}")
    private double defaultTemperature;

    /** 防 SSRF：管理员配置的模型地址只允许访问公网 http/https 地址（内网部署模型时可显式关闭） */
    @Value("${app.ai.ssrf-guard-enabled:true}")
    private boolean ssrfGuardEnabled;

    public LlmSettingsService(LlmSettingRepository repository, SecretCipher cipher, LlmClient llmClient) {
        this.repository = repository;
        this.cipher = cipher;
        this.llmClient = llmClient;
    }

    @Transactional
    public LlmDtos.SettingsView view() {
        LlmSetting row = repository.findById(SETTING_ID).orElse(null);
        String key = row == null ? defaultApiKey : decryptOrNull(row.getApiKeyEnc());
        if (key == null || key.isBlank()) {
            key = defaultApiKey;
        }
        String source = row != null && row.getApiKeyEnc() != null && !row.getApiKeyEnc().isBlank()
                ? "数据库" : (defaultApiKey == null || defaultApiKey.isBlank() ? "未配置" : "环境变量");
        return new LlmDtos.SettingsView(
                row == null ? "deepseek" : row.getProvider(),
                row == null ? defaultBaseUrl : row.getBaseUrl(),
                row == null ? defaultModel : row.getModel(),
                mask(key),
                key != null && !key.isBlank(),
                row == null ? defaultTemperature : row.getTemperature().doubleValue(),
                row == null ? defaultMaxTokens : row.getMaxTokens(),
                row == null || Boolean.TRUE.equals(row.getEnabled()),
                source);
    }

    @Transactional
    public LlmDtos.SettingsView save(LlmDtos.SettingsRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "配置不能为空");
        }
        String baseUrl = trim(request.baseUrl());
        if (baseUrl == null || !(baseUrl.startsWith("http://") || baseUrl.startsWith("https://"))) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Base URL 必须以 http:// 或 https:// 开头");
        }
        try {
            URI.create(baseUrl);
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Base URL 格式不正确");
        }
        if (ssrfGuardEnabled) {
            try {
                UrlSafety.assertPublicHttp(baseUrl);
            } catch (IllegalArgumentException ex) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "Base URL 不允许：" + ex.getMessage());
            }
        }
        String model = trim(request.model());
        if (model == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "模型名称不能为空");
        }
        double temperature = request.temperature() == null ? defaultTemperature : request.temperature();
        if (temperature < 0 || temperature > 2) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "temperature 必须在 0–2 之间");
        }
        int maxTokens = request.maxTokens() == null ? defaultMaxTokens : request.maxTokens();
        if (maxTokens < 50 || maxTokens > 4000) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "maxTokens 必须在 50–4000 之间");
        }

        LlmSetting row = repository.findById(SETTING_ID).orElseGet(() -> {
            LlmSetting created = new LlmSetting();
            created.setProvider("deepseek");
            return created;
        });
        row.setProvider(trim(request.provider()) == null ? "deepseek" : trim(request.provider()));
        row.setBaseUrl(baseUrl);
        row.setModel(model);
        row.setTemperature(BigDecimal.valueOf(temperature));
        row.setMaxTokens(maxTokens);
        row.setEnabled(request.enabled() == null || request.enabled());
        if (request.apiKey() != null && !request.apiKey().isBlank()) {
            row.setApiKeyEnc(cipher.encrypt(request.apiKey().trim()));
        }
        Long userId = SecurityUtils.currentUserId();
        row.setUpdatedBy(userId == null ? 0L : userId);
        repository.save(row);
        return view();
    }

    @Transactional
    public LlmDtos.TestResult test(LlmDtos.SettingsRequest request) {
        RuntimeConfig config = runtimeForTest(request);
        if (config.apiKey() == null || config.apiKey().isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请先填写 API Key");
        }
        long start = System.currentTimeMillis();
        try {
            String reply = llmClient.chat(new LlmClient.ChatConfig(
                    config.baseUrl(), config.apiKey(), config.model(),
                    0.0, 32, config.timeoutSeconds()),
                    "你是连接测试助手，只回复 ok。", "只回复 ok");
            return new LlmDtos.TestResult(true, "连接成功", System.currentTimeMillis() - start, reply);
        } catch (LlmClient.LlmException ex) {
            return new LlmDtos.TestResult(false, ex.getMessage(), System.currentTimeMillis() - start, "");
        }
    }

    @Transactional
    public RuntimeConfig resolve() {
        LlmSetting row = repository.findById(SETTING_ID).orElse(null);
        if (row == null) {
            return new RuntimeConfig(defaultBaseUrl, defaultApiKey, defaultModel,
                    defaultTemperature, defaultMaxTokens, defaultTimeoutSeconds,
                    defaultApiKey != null && !defaultApiKey.isBlank());
        }
        if (!Boolean.TRUE.equals(row.getEnabled())) {
            return new RuntimeConfig(row.getBaseUrl(), "", row.getModel(),
                    row.getTemperature().doubleValue(), row.getMaxTokens(), defaultTimeoutSeconds, false);
        }
        String key = decryptOrNull(row.getApiKeyEnc());
        if (key == null || key.isBlank()) {
            key = defaultApiKey;
        }
        return new RuntimeConfig(row.getBaseUrl(), key, row.getModel(),
                row.getTemperature().doubleValue(), row.getMaxTokens(), defaultTimeoutSeconds,
                key != null && !key.isBlank());
    }

    private RuntimeConfig runtimeForTest(LlmDtos.SettingsRequest request) {
        if (request == null) {
            return resolve();
        }
        String baseUrl = trim(request.baseUrl()) == null ? defaultBaseUrl : trim(request.baseUrl());
        String model = trim(request.model()) == null ? defaultModel : trim(request.model());
        String key = trim(request.apiKey());
        if (key == null) {
            key = resolve().apiKey();
        }
        double temperature = request.temperature() == null ? defaultTemperature : request.temperature();
        int maxTokens = request.maxTokens() == null ? defaultMaxTokens : request.maxTokens();
        return new RuntimeConfig(baseUrl, key, model, temperature, maxTokens, defaultTimeoutSeconds,
                key != null && !key.isBlank());
    }

    private String decryptOrNull(String encrypted) {
        if (encrypted == null || encrypted.isBlank()) {
            return null;
        }
        try {
            return cipher.decrypt(encrypted);
        } catch (Exception ex) {
            log.warn("Cannot decrypt stored LLM key: {}", ex.getMessage());
            return null;
        }
    }

    private String mask(String key) {
        if (key == null || key.isBlank()) {
            return "";
        }
        String suffix = key.length() <= 4 ? "****" : key.substring(key.length() - 4);
        return (key.startsWith("sk-") ? "sk-****" : "****") + suffix;
    }

    private String trim(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record RuntimeConfig(String baseUrl,
                                String apiKey,
                                String model,
                                double temperature,
                                int maxTokens,
                                int timeoutSeconds,
                                boolean configured) {
    }
}
