package com.example.smart_learning.analytics.service;

import com.example.smart_learning.analytics.domain.BehaviorEventType;
import com.example.smart_learning.analytics.domain.ProfileScoreCalculator;
import com.example.smart_learning.analytics.dto.AffinityDto;
import com.example.smart_learning.analytics.entity.UserProfile;
import com.example.smart_learning.analytics.repository.BehaviorEventRepository;
import com.example.smart_learning.analytics.repository.UserProfileRepository;
import com.example.smart_learning.common.datasource.Master;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 定时画像聚合：扫描窗口内有行为的用户，把 behavior_event 汇总成 user_profile 快照。
 *
 * <p>由 ProfileScheduler 薄壳调用，保证 @Master / @Transactional 经过代理生效。
 * 所有快照字段（含近期活跃分）都以数据库明细为准，Redis 只负责实时特征接口。
 */
@Service
@Master
public class ProfileAggregationService {

    private static final Logger log = LoggerFactory.getLogger(ProfileAggregationService.class);

    private final BehaviorEventRepository eventRepository;
    private final UserProfileRepository profileRepository;
    private final ObjectMapper objectMapper;
    private final int aggregationWindowDays;
    private final int realtimeWindowDays;
    private final int eventRetentionDays;

    public ProfileAggregationService(BehaviorEventRepository eventRepository,
                                     UserProfileRepository profileRepository,
                                     ObjectMapper objectMapper,
                                     @Value("${app.analytics.aggregation-window-days:30}") int aggregationWindowDays,
                                     @Value("${app.analytics.realtime-window-days:7}") int realtimeWindowDays,
                                     @Value("${app.analytics.event-retention-days:180}") int eventRetentionDays) {
        this.eventRepository = eventRepository;
        this.profileRepository = profileRepository;
        this.objectMapper = objectMapper;
        this.aggregationWindowDays = Math.max(1, aggregationWindowDays);
        this.realtimeWindowDays = Math.max(1, Math.min(realtimeWindowDays, 30));
        this.eventRetentionDays = Math.max(1, eventRetentionDays);
    }

    @Transactional // 单次聚合在一个事务内完成
    public void aggregate() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime since = now.minusDays(aggregationWindowDays);
        // 找出聚合窗口内有行为的用户
        List<Long> userIds = eventRepository.findActiveUserIds(since);

        for (Long userId : userIds) {
            updateProfile(userId, now, since);
        }

        // 清理超过保留期的原始事件，避免明细表无限增长
        int purged = eventRepository.deleteOlderThan(now.minusDays(eventRetentionDays));
        if (!userIds.isEmpty() || purged > 0) {
            log.info("Profile aggregation finished: users={}, purgedEvents={}", userIds.size(), purged);
        }
    }

    private void updateProfile(Long userId, LocalDateTime now, LocalDateTime since) {
        // 累计各事件类型次数
        Map<String, Long> counts = initCounts();
        for (Object[] row : eventRepository.countByType(userId)) {
            counts.put(String.valueOf(row[0]), asLong(row[1]));
        }

        // 停留、活跃天数、最后活跃
        long dwellSeconds = asLong(eventRepository.sumDwellMs(userId)) / 1000;
        int activeDays = asInt(eventRepository.countActiveDays(userId));
        LocalDateTime lastActive = eventRepository.lastActiveAt(userId);
        // Top 科目 / 内容偏好
        List<String> subjects = topSubjects(userId, since);
        List<AffinityDto> affinity = topTargets(userId, since);

        // 活跃分按近期窗口从数据库明细计算，不依赖 Redis 是否可用。
        Map<String, Long> recentCounts = initCounts();
        LocalDateTime recentSince = now.minusDays(realtimeWindowDays);
        for (Object[] row : eventRepository.countByTypeSince(userId, recentSince)) {
            recentCounts.put(String.valueOf(row[0]), asLong(row[1]));
        }
        long recentDwellSeconds = asLong(eventRepository.sumDwellMsSince(userId, recentSince)) / 1000;
        double activeScore = ProfileScoreCalculator.score(recentCounts, recentDwellSeconds);

        // upsert 画像快照：存在则更新，不存在则新建
        UserProfile profile = profileRepository.findByUserId(userId).orElseGet(UserProfile::new);
        profile.setUserId(userId);
        profile.setEventCount(counts.values().stream().mapToLong(Long::longValue).sum());
        profile.setClickCount(counts.getOrDefault(BehaviorEventType.CLICK.name(), 0L));
        profile.setLikeCount(counts.getOrDefault(BehaviorEventType.LIKE.name(), 0L));
        profile.setFavoriteCount(counts.getOrDefault(BehaviorEventType.FAVORITE.name(), 0L));
        profile.setShareCount(counts.getOrDefault(BehaviorEventType.SHARE.name(), 0L));
        profile.setViewCount(counts.getOrDefault(BehaviorEventType.VIEW.name(), 0L));
        profile.setDwellSeconds(dwellSeconds);
        profile.setActiveDays(activeDays);
        profile.setPreferredSubjects(toJson(subjects));
        profile.setTargetAffinity(toJson(affinity));
        profile.setInterestTags(toJson(buildTags(subjects, counts, dwellSeconds, activeDays)));
        profile.setActiveScore(BigDecimal.valueOf(activeScore));
        profile.setLastActiveAt(lastActive);
        profile.setComputedAt(now);
        profileRepository.save(profile);
    }

    private List<String> topSubjects(Long userId, LocalDateTime since) {
        List<SubjectCount> rows = new ArrayList<>();
        for (Object[] row : eventRepository.countBySubjectSince(userId, since)) {
            rows.add(new SubjectCount(String.valueOf(row[0]), asLong(row[1])));
        }
        return rows.stream()
                .sorted(Comparator.comparingLong(SubjectCount::count).reversed())
                .limit(5)
                .map(SubjectCount::subject)
                .toList();
    }

    private List<AffinityDto> topTargets(Long userId, LocalDateTime since) {
        List<TargetCount> rows = new ArrayList<>();
        for (Object[] row : eventRepository.countByTargetSince(userId, since)) {
            if (row[1] == null) {
                continue;
            }
            rows.add(new TargetCount(String.valueOf(row[0]), asLong(row[1]), asLong(row[2])));
        }
        return rows.stream()
                .sorted(Comparator.comparingLong(TargetCount::count).reversed())
                .limit(10)
                .map(row -> new AffinityDto(row.targetType(), row.targetId(), row.count()))
                .toList();
    }

    // 规则标签：阈值集中在这里，后续可按业务调整
    private List<String> buildTags(List<String> subjects, Map<String, Long> counts,
                                   long dwellSeconds, int activeDays) {
        List<String> tags = new ArrayList<>(subjects);
        long interactions = counts.getOrDefault(BehaviorEventType.LIKE.name(), 0L)
                + counts.getOrDefault(BehaviorEventType.FAVORITE.name(), 0L)
                + counts.getOrDefault(BehaviorEventType.SHARE.name(), 0L);
        long eventCount = counts.values().stream().mapToLong(Long::longValue).sum();

        if (dwellSeconds >= 3600) {
            tags.add("深度学习");
        }
        if (counts.getOrDefault(BehaviorEventType.FAVORITE.name(), 0L) >= 3) {
            tags.add("收藏党");
        }
        if (interactions >= 5) {
            tags.add("互动活跃");
        }
        if (activeDays >= 7) {
            tags.add("高活跃");
        }
        if (counts.getOrDefault(BehaviorEventType.VIEW.name(), 0L)
                + counts.getOrDefault(BehaviorEventType.CLICK.name(), 0L) >= 20
                && dwellSeconds < 600) {
            tags.add("浏览型");
        }
        if (activeDays <= 1 && eventCount <= 5) {
            tags.add("新用户");
        }
        return tags.stream().distinct().limit(10).toList();
    }

    private Map<String, Long> initCounts() {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (BehaviorEventType type : BehaviorEventType.values()) {
            counts.put(type.name(), 0L);
        }
        return counts;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JacksonException ex) {
            throw new IllegalStateException("用户画像 JSON 序列化失败", ex);
        }
    }

    private long asLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private int asInt(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private record SubjectCount(String subject, long count) {
    }

    private record TargetCount(String targetType, long targetId, long count) {
    }
}
