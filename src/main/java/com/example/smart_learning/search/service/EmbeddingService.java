package com.example.smart_learning.search.service;

import com.example.smart_learning.search.config.SearchProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 调用本机 embedding 服务（兼容 Ollama /api/embed）。
 * 失败后 30 秒内短路，避免每次搜索都等超时；由调用方降级为纯 BM25。
 */
//调用本机 bge-m3 embedding 服务（`/api/embed`），失败 30s 熔断
@Service
public class EmbeddingService {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingService.class);
    private static final int MAX_TEXT_LENGTH = 1000;
    private static final long FAILURE_COOLDOWN_MS = 30_000;

    private final SearchProperties props;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final Map<String, List<Float>> cache = new ConcurrentHashMap<>();
    private volatile long retryAfter = 0L;

    public EmbeddingService(SearchProperties props, ObjectMapper objectMapper) {
        this.props = props;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(8));
        this.restClient = RestClient.builder()
                .baseUrl(props.getEmbedding().getBaseUrl())
                .requestFactory(factory)
                .build();
    }

    public boolean isEnabled() {
        return props.getEmbedding().isEnabled();
    }

    public List<Float> embed(String text) {
        if (!isEnabled() || text == null || text.isBlank()) {
            return null;
        }
        if (System.currentTimeMillis() < retryAfter) {
            return null;
        }
        String normalized = text.length() > MAX_TEXT_LENGTH ? text.substring(0, MAX_TEXT_LENGTH) : text;
        List<Float> cached = cache.get(normalized);
        if (cached != null) {
            return cached;
        }
        List<Float> vector = requestEmbedding(normalized);
        if (vector != null && !vector.isEmpty()) {
            if (cache.size() > 10_000) {
                cache.clear();
            }
            cache.put(normalized, vector);
        }
        return vector;
    }

    private List<Float> requestEmbedding(String text) {
        try {
            Map<String, Object> body = Map.of(
                    "model", props.getEmbedding().getModel(),
                    "input", List.of(text));
            String response = restClient.post()
                    .uri("/api/embed")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
            if (response == null) {
                return null;
            }
            JsonNode root = objectMapper.readTree(response);
            JsonNode embeddings = root.path("embeddings");
            if (!embeddings.isArray() || embeddings.size() == 0) {
                log.warn("embedding response has no embeddings: {}",
                        response.length() > 300 ? response.substring(0, 300) : response);
                return null;
            }
            JsonNode vector = embeddings.get(0);
            log.debug("embedding response dims={}", vector.size());
            List<Float> result = new ArrayList<>(vector.size());
            for (JsonNode value : vector) {
                result.add((float) value.asDouble());
            }
            return result;
        } catch (Exception ex) {
            retryAfter = System.currentTimeMillis() + FAILURE_COOLDOWN_MS;
            log.warn("embedding request failed, fallback to BM25: {}", ex.getMessage());
            return null;
        }
    }
}
