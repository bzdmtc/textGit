package com.example.smart_learning.search.sync;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * 业务侧只负责发布事件；真正发送在事务提交后由 {@link SearchSyncKafkaBridge} 完成。
 */
//业务侧发布 Spring 事件
@Component
public class SearchSyncPublisher {

    private final ApplicationEventPublisher events;

    public SearchSyncPublisher(ApplicationEventPublisher events) {
        this.events = events;
    }

    public void courseUpsert(Long id) {
        events.publishEvent(SearchSyncEvent.courseUpsert(id));
    }

    public void courseDelete(Long id) {
        events.publishEvent(SearchSyncEvent.courseDelete(id));
    }

    public void universityUpsert(Long id) {
        events.publishEvent(SearchSyncEvent.universityUpsert(id));
    }

    public void universityDelete(Long id) {
        events.publishEvent(SearchSyncEvent.universityDelete(id));
    }
}
