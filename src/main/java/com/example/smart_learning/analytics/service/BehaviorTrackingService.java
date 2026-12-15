package com.example.smart_learning.analytics.service;

import com.example.smart_learning.analytics.domain.BehaviorEventType;
import com.example.smart_learning.analytics.dto.TrackBatchRequest;
import com.example.smart_learning.analytics.dto.TrackEventRequest;
import com.example.smart_learning.analytics.dto.TrackResponse;
import com.example.smart_learning.analytics.entity.BehaviorEvent;
import com.example.smart_learning.analytics.repository.BehaviorEventRepository;
import com.example.smart_learning.common.datasource.Master;
import com.example.smart_learning.security.SecurityUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 埋点写入：事件落 behavior_event，同时更新 Redis 实时特征。
 * 登录用户按 userId 归集；未登录用户以 anonymousId 保留原始事件，不参与画像聚合。
 */
@Service
@Master // 埋点写主库，避免主从延迟
public class BehaviorTrackingService {

    private static final Logger log = LoggerFactory.getLogger(BehaviorTrackingService.class);

    private final BehaviorEventRepository eventRepository;
    private final RealtimeFeatureService realtimeFeatureService;
    private final ObjectMapper objectMapper;

    public BehaviorTrackingService(BehaviorEventRepository eventRepository,
                                   RealtimeFeatureService realtimeFeatureService,
                                   ObjectMapper objectMapper) {
        this.eventRepository = eventRepository;
        this.realtimeFeatureService = realtimeFeatureService;
        this.objectMapper = objectMapper;
    }

    @Transactional // 批量落库保持一致性
    public TrackResponse track(TrackBatchRequest request) {
        Long userId = SecurityUtils.currentUserId(); // 从 JWT 取当前用户，匿名请求为 null
        String anonymousId = truncate(request.anonymousId(), 64);
        if (anonymousId == null) {
            anonymousId = "anon-" + UUID.randomUUID();
        }

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        List<BehaviorEvent> entities = new ArrayList<>();
        Set<String> batchEventIds = new HashSet<>();

        for (TrackEventRequest item : request.events()) {
            BehaviorEventType type = BehaviorEventType.parse(item.type()); // 白名单校验，非法类型直接拒绝
            String eventId = truncate(item.eventId(), 64);
            if (eventId == null || eventId.isBlank()) {
                eventId = UUID.randomUUID().toString();
            }
            // 批内去重 + 数据库唯一索引去重
            if (!batchEventIds.add(eventId) || eventRepository.existsByEventId(eventId)) {
                continue;
            }

            BehaviorEvent event = new BehaviorEvent();
            event.setEventId(eventId);
            event.setUserId(userId);
            event.setAnonymousId(anonymousId);
            event.setEventType(type.name());
            event.setTargetType(upper(truncate(item.targetType(), 32)));
            event.setTargetId(item.targetId());
            event.setPagePath(truncate(item.page(), 300));
            event.setSubject(truncate(item.subject(), 32));
            event.setDurationMs(type == BehaviorEventType.DWELL
                    ? Math.max(0, item.durationMs() == null ? 0 : item.durationMs())
                    : null); // 只有 DWELL 记录停留时长
            event.setMetadata(serializeMetadata(item.metadata()));
            event.setOccurredAt(now); // 使用服务端时间，避免前端伪造
            entities.add(event);
        }

        if (!entities.isEmpty()) {
            eventRepository.saveAll(entities); // 批量落库
            realtimeFeatureService.record(userId, entities); // 同步更新 Redis 实时特征
        }
        log.debug("Tracked {} events for user {}", entities.size(), userId);
        return new TrackResponse(entities.size());
    }

    private String serializeMetadata(Object metadata) {
        if (metadata == null || (metadata instanceof java.util.Map<?, ?> map && map.isEmpty())) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (JacksonException ex) {
            log.debug("Skip invalid tracking metadata: {}", ex.getMessage());
            return null;
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.length() <= maxLength ? trimmed : trimmed.substring(0, maxLength);
    }

    private String upper(String value) {
        return value == null ? null : value.toUpperCase();
    }
}
