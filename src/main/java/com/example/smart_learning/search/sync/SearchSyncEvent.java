package com.example.smart_learning.search.sync;

/**
 * 搜索同步事件。type=course/university，action=UPSERT/DELETE。
 */
//同步事件 record：`type(course/university)+id+action(UPSERT/DELETE)`，`key()=type:id`
public record SearchSyncEvent(String type, Long id, String action) {

    public static final String COURSE = "course";
    public static final String UNIVERSITY = "university";
    public static final String UPSERT = "UPSERT";
    public static final String DELETE = "DELETE";

    public static SearchSyncEvent courseUpsert(Long id) {
        return new SearchSyncEvent(COURSE, id, UPSERT);
    }

    public static SearchSyncEvent courseDelete(Long id) {
        return new SearchSyncEvent(COURSE, id, DELETE);
    }

    public static SearchSyncEvent universityUpsert(Long id) {
        return new SearchSyncEvent(UNIVERSITY, id, UPSERT);
    }

    public static SearchSyncEvent universityDelete(Long id) {
        return new SearchSyncEvent(UNIVERSITY, id, DELETE);
    }

    /** Kafka key：同一文档的更新落到同一分区，保证顺序。 */
    public String key() {
        return type + ":" + id;
    }
}
