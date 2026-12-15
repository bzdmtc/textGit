package com.example.smart_learning.analytics.service;

import com.example.smart_learning.analytics.domain.BehaviorEventType;
import com.example.smart_learning.analytics.domain.ProfileScoreCalculator;
import com.example.smart_learning.analytics.dto.AffinityDto;
import com.example.smart_learning.analytics.dto.RealtimeFeatureDto;
import com.example.smart_learning.analytics.entity.BehaviorEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 实时特征存储：埋点写入时同步更新 Redis，查询时直接读最近 N 天窗口。
 *
 * <p>Key 设计：
 * <ul>
 *   <li>analytics:rt:{userId}:{yyyyMMdd} —— 每日行为计数 Hash，TTL 32 天</li>
 *   <li>analytics:interest:{userId} —— 科目/内容偏好 ZSet，TTL 60 天</li>
 *   <li>analytics:last:{userId} —— 最后活跃时间，TTL 60 天</li>
 * </ul>
 * Redis 不可用时只记录告警，不阻断埋点落库。
 */
@Service
public class RealtimeFeatureService {

    private static final Logger log = LoggerFactory.getLogger(RealtimeFeatureService.class);

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String DAY_KEY = "analytics:rt:%d:%s";
    private static final String INTEREST_KEY = "analytics:interest:%d";
    private static final String LAST_KEY = "analytics:last:%d";
    private static final String DWELL_MS_FIELD = "DWELL_MS";
    private static final String SUBJECT_PREFIX = "SUBJECT:";
    private static final String TARGET_PREFIX = "TARGET:";

    private static final Duration DAY_TTL = Duration.ofDays(32);      // 每日计数保留 32 天
    private static final Duration INTEREST_TTL = Duration.ofDays(60); // 偏好和最后活跃保留 60 天

    private final StringRedisTemplate redis;

    public RealtimeFeatureService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void record(Long userId, List<BehaviorEvent> events) {
        if (userId == null || events == null || events.isEmpty()) {
            return; // 匿名事件不写实时特征
        }
        try {
            LocalDateTime lastActive = null;
            for (BehaviorEvent event : events) {
                // 每日计数 Hash：field 是事件类型，value 是次数
                String dayKey = DAY_KEY.formatted(userId, event.getOccurredAt().format(DAY));
                redis.opsForHash().increment(dayKey, event.getEventType(), 1);
                if ("DWELL".equals(event.getEventType()) && event.getDurationMs() != null) {
                    // 停留时长单独累计，后续按分钟折算活跃分
                    redis.opsForHash().increment(dayKey, DWELL_MS_FIELD, event.getDurationMs());
                }
                redis.expire(dayKey, DAY_TTL);

                // 科目/内容偏好 ZSet：成员是 SUBJECT:政治 或 TARGET:COURSE:1
                String interestKey = INTEREST_KEY.formatted(userId);
                double weight = interestWeight(event.getEventType());
                boolean touchedInterest = false;
                if (event.getSubject() != null && !event.getSubject().isBlank()) {
                    redis.opsForZSet().incrementScore(interestKey,
                            SUBJECT_PREFIX + event.getSubject(), weight);
                    touchedInterest = true;
                }
                if (event.getTargetType() != null && event.getTargetId() != null) {
                    redis.opsForZSet().incrementScore(interestKey,
                            TARGET_PREFIX + event.getTargetType() + ":" + event.getTargetId(), weight);
                    touchedInterest = true;
                }
                if (touchedInterest) {
                    redis.expire(interestKey, INTEREST_TTL);
                }

                if (lastActive == null || event.getOccurredAt().isAfter(lastActive)) {
                    lastActive = event.getOccurredAt();
                }
            }
            if (lastActive != null) {
                // 记录最后活跃时间，画像详情里展示
                redis.opsForValue().set(LAST_KEY.formatted(userId), lastActive.toString(), INTEREST_TTL);
            }
        } catch (RuntimeException ex) {
            // Redis 故障只告警，不阻断埋点落库
            log.warn("Realtime feature update skipped for user {}: {}", userId, ex.getMessage());
        }
    }

    public RealtimeFeatureDto snapshot(Long userId, int windowDays) {
        int days = Math.max(1, Math.min(windowDays, 30));
        Map<String, Long> counts = new LinkedHashMap<>();
        for (BehaviorEventType type : BehaviorEventType.values()) {
            counts.put(type.name(), 0L);
        }
        long dwellMs = 0L;
        int activeDays = 0;
        LocalDateTime lastActive = null;

        try {
            LocalDate today = LocalDate.now(ZoneOffset.UTC);
            // 汇总最近 N 天的每日 Hash
            for (int i = 0; i < days; i++) {
                String key = DAY_KEY.formatted(userId, today.minusDays(i).format(DAY));
                Map<Object, Object> entries = redis.opsForHash().entries(key);
                if (entries.isEmpty()) {
                    continue;
                }
                activeDays++; // 有行为的天数就是活跃天数
                for (Map.Entry<Object, Object> entry : entries.entrySet()) {
                    String field = String.valueOf(entry.getKey());
                    long value = parseLong(entry.getValue());
                    if (DWELL_MS_FIELD.equals(field)) {
                        dwellMs += value;
                    } else if (counts.containsKey(field)) {
                        counts.merge(field, value, Long::sum);
                    }
                }
            }

            // 读取偏好 ZSet，按权重倒序取 Top 科目和 Top 内容
            Set<ZSetOperations.TypedTuple<String>> tuples = redis.opsForZSet()
                    .reverseRangeWithScores(INTEREST_KEY.formatted(userId), 0, 39);
            List<AffinityDto> targets = new ArrayList<>();
            List<SubjectScore> subjects = new ArrayList<>();
            if (tuples != null) {
                for (ZSetOperations.TypedTuple<String> tuple : tuples) {
                    String member = tuple.getValue();
                    double score = tuple.getScore() == null ? 0.0 : tuple.getScore();
                    if (member == null) {
                        continue;
                    }
                    if (member.startsWith(SUBJECT_PREFIX)) {
                        subjects.add(new SubjectScore(member.substring(SUBJECT_PREFIX.length()), score));
                    } else if (member.startsWith(TARGET_PREFIX)) {
                        String[] parts = member.substring(TARGET_PREFIX.length()).split(":", 2);
                        if (parts.length == 2) {
                            try {
                                targets.add(new AffinityDto(parts[0], Long.parseLong(parts[1]), score));
                            } catch (NumberFormatException ignored) {
                                // 忽略被外部写坏的 member
                            }
                        }
                    }
                }
            }

            String last = redis.opsForValue().get(LAST_KEY.formatted(userId));
            if (last != null && !last.isBlank()) {
                try {
                    lastActive = LocalDateTime.parse(last);
                } catch (RuntimeException ignored) {
                    // 时间格式异常时保持 null
                }
            }

            return new RealtimeFeatureDto(
                    userId,
                    days,
                    counts,
                    dwellMs / 1000,
                    activeDays,
                    ProfileScoreCalculator.score(counts, dwellMs / 1000),
                    subjects.stream()
                            .sorted(Comparator.comparingDouble(SubjectScore::score).reversed())
                            .limit(5)
                            .map(SubjectScore::subject)
                            .toList(),
                    targets.stream()
                            .sorted(Comparator.comparingDouble(AffinityDto::score).reversed())
                            .limit(10)
                            .toList(),
                    lastActive);
        } catch (RuntimeException ex) {
            // Redis 不可用时返回空窗口，不影响接口可用性
            log.warn("Realtime feature snapshot skipped for user {}: {}", userId, ex.getMessage());
            return new RealtimeFeatureDto(userId, days, counts, 0L, 0, 0.0, List.of(), List.of(), null);
        }
    }

    private double interestWeight(String eventType) {
        return switch (eventType) {
            case "LIKE" -> 2.0;
            case "FAVORITE" -> 3.0;
            case "SHARE" -> 2.0;
            case "VIEW" -> 0.5;
            case "DWELL" -> 0.5;
            default -> 1.0;
        };
    }

    private long parseLong(Object value) {
        if (value == null) {
            return 0L;
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return 0L;
        }
    }

    private record SubjectScore(String subject, double score) {
    }
}
