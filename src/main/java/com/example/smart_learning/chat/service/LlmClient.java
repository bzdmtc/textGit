package com.example.smart_learning.chat.service;

import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * OpenAI 兼容接口的薄封装：普通对话 + SSE 流式对话。
 * 不依赖任何厂商 SDK，base-url/model 都可配置。
 */
@Service
public class LlmClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public LlmClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public String chat(ChatConfig config, String system, String user) {
        try {
            HttpRequest request = buildRequest(config, system, user, false);
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new LlmException("HTTP " + response.statusCode() + ": " + truncate(response.body()));
            }
            JsonNode root = objectMapper.readTree(response.body());
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            if (content.isBlank()) {
                throw new LlmException("模型返回为空");
            }
            return content.trim();
        } catch (LlmException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LlmException("调用模型失败: " + ex.getMessage(), ex);
        }
    }

    public String stream(ChatConfig config, String system, String user, Consumer<String> onDelta) {  // AI 第 5 步：逐行读取 SSE data:
        try {
            HttpRequest request = buildRequest(config, system, user, true);
            HttpResponse<Stream<String>> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofLines());
            if (response.statusCode() != 200) {
                String body = response.body().limit(20).reduce("", (a, b) -> a + b);
                throw new LlmException("HTTP " + response.statusCode() + ": " + truncate(body));
            }
            StringBuilder full = new StringBuilder();
            AtomicReference<RuntimeException> failure = new AtomicReference<>();
            try (Stream<String> lines = response.body()) {
                var iterator = lines.iterator();
                while (iterator.hasNext()) {
                    String line = iterator.next();
                    if (line == null || !line.startsWith("data:")) {
                        continue;
                    }
                    String data = line.substring(5).trim();
                    if ("[DONE]".equals(data)) {
                        break;
                    }
                    try {
                        JsonNode node = objectMapper.readTree(data);
                        String delta = node.path("choices").path(0).path("delta").path("content").asText("");
                        if (!delta.isEmpty()) {
                            full.append(delta);
                            onDelta.accept(delta);
                        }
                    } catch (Exception ex) {
                        failure.set(new LlmException("解析流式响应失败: " + ex.getMessage(), ex));
                        break;
                    }
                }
            }
            if (failure.get() != null) {
                throw failure.get();
            }
            if (full.isEmpty()) {
                throw new LlmException("模型流式返回为空");
            }
            return full.toString().trim();
        } catch (LlmException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LlmException("调用模型失败: " + ex.getMessage(), ex);
        }
    }

    private HttpRequest buildRequest(ChatConfig config, String system, String user, boolean stream) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", config.model());
        body.put("messages", List.of(
                Map.of("role", "system", "content", system),
                Map.of("role", "user", "content", user)));
        body.put("temperature", config.temperature());
        body.put("max_tokens", config.maxTokens());
        body.put("stream", stream);
        String json = objectMapper.writeValueAsString(body);

        return HttpRequest.newBuilder(URI.create(normalizeEndpoint(config.baseUrl())))
                .timeout(Duration.ofSeconds(config.timeoutSeconds()))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + config.apiKey())
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
    }

    private String normalizeEndpoint(String configured) {
        String base = configured == null || configured.isBlank()
                ? "https://api.deepseek.com" : configured.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base.endsWith("/chat/completions") ? base : base + "/chat/completions";
    }

    private String truncate(String text) {
        if (text == null) {
            return "";
        }
        return text.length() > 300 ? text.substring(0, 300) : text;
    }

    public record ChatConfig(String baseUrl,
                             String apiKey,
                             String model,
                             double temperature,
                             int maxTokens,
                             int timeoutSeconds) {
    }

    public static class LlmException extends RuntimeException {
        public LlmException(String message) {
            super(message);
        }

        public LlmException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
