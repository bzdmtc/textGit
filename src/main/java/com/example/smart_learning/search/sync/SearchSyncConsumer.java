package com.example.smart_learning.search.sync;

import com.example.smart_learning.search.service.SearchIndexService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 消费 Canal 投递到 Kafka 的 MySQL binlog 变更消息（flat message JSON），
 * 按表名与主键幂等重建/删除 ES 文档。
 * 业务代码不再手动发布同步事件，任何方式修改 course / university / university_major 都会触发同步。
 * 项目全局 spring.kafka.listener.auto-startup=false，这里显式开启。
 */
@Component
public class SearchSyncConsumer {

    private static final Logger log = LoggerFactory.getLogger(SearchSyncConsumer.class);

    private final ObjectMapper objectMapper;
    private final SearchIndexService searchIndexService;

    public SearchSyncConsumer(ObjectMapper objectMapper, SearchIndexService searchIndexService) {
        this.objectMapper = objectMapper;
        this.searchIndexService = searchIndexService;
    }

    @KafkaListener(
            topics = "${app.search.sync.topic:search-sync}",
            groupId = "smart-learning-search",
            autoStartup = "true")
    public void consume(String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            String table = root.path("table").asText("");
            String type = root.path("type").asText("");
            JsonNode data = root.path("data");
            if (table.isEmpty() || !data.isArray() || data.size() == 0) {
                // DDL 或空变更消息，忽略
                return;
            }
            switch (table) {
                case "course" -> syncCourse(type, data);
                case "university" -> syncUniversity(type, data);
                case "university_major" -> syncUniversityByMajor(data);
                default -> {
                    // 不在订阅范围（Canal filter 已限制），忽略
                }
            }
        } catch (Exception ex) {
            // 毒消息不抛出，避免无限重试；由全量重建/对账兜底
            log.warn("search sync consume failed: {}", payload, ex);
        }
    }

    private void syncCourse(String type, JsonNode data) throws Exception {
        boolean delete = "DELETE".equalsIgnoreCase(type);
        for (Long id : distinctIds(data, "id")) {
            if (delete) {
                searchIndexService.deleteCourse(id);
            } else {
                searchIndexService.indexCourse(id);
            }
        }
    }

    private void syncUniversity(String type, JsonNode data) throws Exception {
        boolean delete = "DELETE".equalsIgnoreCase(type);
        for (Long id : distinctIds(data, "id")) {
            if (delete) {
                searchIndexService.deleteUniversity(id);
            } else {
                searchIndexService.indexUniversity(id);
            }
        }
    }

    /** 专业增删改会改变院校文档的 majorCount，按 university_id 重建所属院校文档。 */
    private void syncUniversityByMajor(JsonNode data) throws Exception {
        for (Long universityId : distinctIds(data, "university_id")) {
            searchIndexService.indexUniversity(universityId);
        }
    }

    /** 提取主键列并去重（同一条消息里同一文档的多次变更只重建一次）。 */
    private List<Long> distinctIds(JsonNode data, String column) {
        Set<Long> ids = new LinkedHashSet<>();
        for (JsonNode row : data) {
            String value = row.path(column).asText("");
            if (value.isBlank()) {
                continue;
            }
            try {
                ids.add(Long.valueOf(value));
            } catch (NumberFormatException ex) {
                log.warn("search sync invalid {} value: {}", column, value);
            }
        }
        return new ArrayList<>(ids);
    }
}
