package com.example.smart_learning.search.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
//`app.search.*` 配置绑定：索引名、别名、demo 索引、Canal 变更 Kafka topic、embedding 参数
@Getter
@Setter
@ConfigurationProperties(prefix = "app.search")
public class SearchProperties {

    private String courseIndex = "sl_course_v1";
    private String courseAlias = "sl_course";
    private String universityIndex = "sl_university_v1";
    private String universityAlias = "sl_university";
    private String demoIndex = "sl_demo_page_v1";
    private Embedding embedding = new Embedding();
    private Sync sync = new Sync();

    @Getter
    @Setter
    public static class Sync {
        private String topic = "search-sync";
    }

    @Getter
    @Setter
    public static class Embedding {
        private boolean enabled = false;
        private String baseUrl = "http://localhost:11434";
        private String model = "bge-m3";
        private int dims = 1024;
    }
}
