package com.example.smart_learning.search.service;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 启动时确保搜索索引与别名存在；ES 未就绪时只记录告警，不阻塞应用启动。
 */
//`ApplicationRunner`：启动时确保索引存在 + 空索引自动导入
@Component
public class SearchIndexInitializer implements ApplicationRunner {

    private final SearchIndexService searchIndexService;

    public SearchIndexInitializer(SearchIndexService searchIndexService) {
        this.searchIndexService = searchIndexService;
    }

    @Override
    public void run(ApplicationArguments args) {
        searchIndexService.ensureIndices();
        searchIndexService.seedIfEmpty();
    }
}
