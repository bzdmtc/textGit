package com.example.smart_learning.chat.ws;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 聊天事件出口。
 * 单机模式直接写本机 WebSocket；设置 CHAT_REDIS_PUBSUB_ENABLED=true 后走 Redis Pub/Sub，
 * 让多台后端实例上的用户也能收到消息。
 */
@Component
public class ChatEventBus {

    public static final String CHANNEL = "chat:events";
    private static final Logger log = LoggerFactory.getLogger(ChatEventBus.class);

    private final ChatSessionRegistry registry;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    @Value("${app.chat.redis-pubsub-enabled:false}")
    private boolean pubSubEnabled;

    public ChatEventBus(ChatSessionRegistry registry,
                        StringRedisTemplate redis,
                        ObjectMapper objectMapper) {
        this.registry = registry;
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    public void sendToUser(Long userId, Object payload) {  // 第 7 步：单机直推 / Redis Pub/Sub 广播
        if (userId == null) {
            return;
        }
        if (!pubSubEnabled) {
            registry.sendToUser(userId, payload);
            return;
        }
        publish(userId, payload);
    }

    public void broadcast(Object payload) {
        if (!pubSubEnabled) {
            registry.broadcast(payload);
            return;
        }
        publish(null, payload);
    }

    private void publish(Long targetUserId, Object payload) {
        try {
            Map<String, Object> envelope = new LinkedHashMap<>();
            envelope.put("targetUserId", targetUserId);
            envelope.put("payload", payload);
            redis.convertAndSend(CHANNEL, objectMapper.writeValueAsString(envelope));
        } catch (Exception ex) {
            log.warn("Redis Pub/Sub publish failed, fallback to local: {}", ex.getMessage());
            if (targetUserId == null) {
                registry.broadcast(payload);
            } else {
                registry.sendToUser(targetUserId, payload);
            }
        }
    }
}
