package com.example.smart_learning.search.sync;

import com.example.smart_learning.search.config.SearchProperties;
import tools.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 事务提交后异步发送搜索同步事件。
 * 不在请求线程里等 Kafka metadata：Kafka 不可用时 send 最长会阻塞 max.block.ms，
 * 放到专用线程池可避免拖慢后台保存课程/院校。
 */
//事务提交后异步发 Kafka（`@TransactionalEventListener(AFTER_COMMIT)` + 专用线程池）
@Component
public class SearchSyncKafkaBridge {

    private static final Logger log = LoggerFactory.getLogger(SearchSyncKafkaBridge.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final SearchProperties props;
    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    public SearchSyncKafkaBridge(KafkaTemplate<String, String> kafkaTemplate,
                                 ObjectMapper objectMapper,
                                 SearchProperties props) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.props = props;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onSearchSync(SearchSyncEvent event) {
        executor.submit(() -> {
            try {
                String payload = objectMapper.writeValueAsString(event);
                kafkaTemplate.send(props.getSync().getTopic(), event.key(), payload)
                        .whenComplete((result, ex) -> {
                            if (ex != null) {
                                log.warn("search sync send failed: {}", event.key(), ex);
                            }
                        });
            } catch (Exception ex) {
                log.warn("search sync serialize failed: {}", event, ex);
            }
        });
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdown();
    }
}
