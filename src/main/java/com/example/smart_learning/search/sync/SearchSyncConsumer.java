package com.example.smart_learning.search.sync;

import com.example.smart_learning.search.service.SearchIndexService;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * 消费搜索同步事件，按业务主键幂等写入 ES。
 * 项目全局 spring.kafka.listener.auto-startup=false，这里显式开启。
 */
//`Kafka 消费者：按事件幂等 upsert/delete ES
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
            SearchSyncEvent event = objectMapper.readValue(payload, SearchSyncEvent.class);
            if (SearchSyncEvent.COURSE.equals(event.type())) {
                if (SearchSyncEvent.DELETE.equals(event.action())) {
                    searchIndexService.deleteCourse(event.id());
                } else {
                    searchIndexService.indexCourse(event.id());
                }
            } else if (SearchSyncEvent.UNIVERSITY.equals(event.type())) {
                if (SearchSyncEvent.DELETE.equals(event.action())) {
                    searchIndexService.deleteUniversity(event.id());
                } else {
                    searchIndexService.indexUniversity(event.id());
                }
            }
        } catch (Exception ex) {
            // 毒消息不抛出，避免无限重试；由全量重建/对账兜底
            log.warn("search sync consume failed: {}", payload, ex);
        }
    }
}
