package com.example.smart_learning.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.CustomizableThreadFactory;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Configuration(proxyBeanMethods = false)
public class WorkerPools {

    @Bean(destroyMethod = "shutdown")
    public ThreadPoolExecutor chatReplies() {
        return bounded("chat-ai-", 2, 64);
    }

    @Bean(destroyMethod = "shutdown")
    public ThreadPoolExecutor searchUpdates() {
        return bounded("search-sync-", 2, 256);
    }

    // 队列满时由提交线程执行，向上游施加背压，避免静默丢弃任务。
    public static ThreadPoolExecutor bounded(String prefix, int workers, int capacity) {
        return new ThreadPoolExecutor(workers, workers, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(capacity), new CustomizableThreadFactory(prefix),
                new ThreadPoolExecutor.CallerRunsPolicy());
    }
}
