package com.example.smart_learning.analytics.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 用户画像聚合定时任务入口：只负责触发，事务逻辑在 ProfileAggregationService。
 * 与 TradeScheduler 保持一致，避免调度线程绕过代理导致数据源路由错误。
 */
@Component
// 可通过 app.analytics.scheduler-enabled 关闭定时任务，方便测试
@ConditionalOnProperty(name = "app.analytics.scheduler-enabled", havingValue = "true", matchIfMissing = true)
public class ProfileScheduler {

    private final ProfileAggregationService aggregationService;

    public ProfileScheduler(ProfileAggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    // 默认每 5 分钟执行一次，间隔可通过配置调整
    @Scheduled(
            fixedDelayString = "${app.analytics.scheduler-fixed-delay-ms:300000}",
            initialDelayString = "${app.analytics.scheduler-initial-delay-ms:60000}"
    )
    public void run() {
        // 这里只负责触发；事务和数据源路由在 ProfileAggregationService 中生效
        aggregationService.aggregate();
    }
}
