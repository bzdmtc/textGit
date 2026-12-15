package com.example.smart_learning.chat.service;

import com.example.smart_learning.chat.ws.ChatEventBus;
import com.example.smart_learning.chat.ws.ChatSessionRegistry;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;

/**
 * 在线状态：Redis 负责“跨请求/跨实例可见”，本地 session 负责“本机是否还有连接”。
 * key 的 TTL 是 75 秒，前端每 25 秒发一次 PING 续期；异常断线最多 75 秒后自动变离线。
 */
@Service
public class ChatPresenceService {

    private static final Duration ONLINE_TTL = Duration.ofSeconds(75);
    private static final String ONLINE_KEY = "chat:online:";

    private final StringRedisTemplate redis;
    private final ChatSessionRegistry registry;
    private final ChatEventBus eventBus;

    public ChatPresenceService(StringRedisTemplate redis,
                               ChatSessionRegistry registry,
                               ChatEventBus eventBus) {
        this.redis = redis;
        this.registry = registry;
        this.eventBus = eventBus;
    }

    public boolean isOnline(Long userId) {
        return userId != null
                && (registry.isLocallyOnline(userId) || Boolean.TRUE.equals(redis.hasKey(ONLINE_KEY + userId)));
    }

    public void connected(Long userId) {  // 第 4 步：上线，Redis 连接计数 + TTL
        Long count = redis.opsForValue().increment(ONLINE_KEY + userId);
        if (count != null && count <= 1) {
            redis.expire(ONLINE_KEY + userId, ONLINE_TTL);
        }
        broadcast(userId, true);
    }

    public void heartbeat(Long userId) {  // 第 9 步：心跳续期
        if (Boolean.TRUE.equals(redis.hasKey(ONLINE_KEY + userId))) {
            redis.expire(ONLINE_KEY + userId, ONLINE_TTL);
        } else {
            redis.opsForValue().set(ONLINE_KEY + userId, "1", ONLINE_TTL);
        }
    }

    public void disconnected(Long userId) {  // 第 9 步：断线，计数减到 0 后离线
        Long remaining = redis.opsForValue().decrement(ONLINE_KEY + userId);
        if (remaining == null || remaining <= 0) {
            redis.delete(ONLINE_KEY + userId);
            broadcast(userId, false);
        }
    }

    private void broadcast(Long userId, boolean online) {
        eventBus.broadcast(Map.of(
                "type", "PRESENCE",
                "userId", userId,
                "online", online));
    }
}
