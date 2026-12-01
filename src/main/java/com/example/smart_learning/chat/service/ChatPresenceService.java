package com.example.smart_learning.chat.service;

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

    public ChatPresenceService(StringRedisTemplate redis, ChatSessionRegistry registry) {
        this.redis = redis;
        this.registry = registry;
    }

    public boolean isOnline(Long userId) {
        return userId != null
                && (registry.isLocallyOnline(userId) || Boolean.TRUE.equals(redis.hasKey(ONLINE_KEY + userId)));
    }

    public void connected(Long userId) {
        redis.opsForValue().set(ONLINE_KEY + userId, "1", ONLINE_TTL);
        broadcast(userId, true);
    }

    public void heartbeat(Long userId) {
        redis.opsForValue().set(ONLINE_KEY + userId, "1", ONLINE_TTL);
    }

    public void disconnected(Long userId) {
        if (registry.localConnectionCount(userId) > 0) {
            return;
        }
        redis.delete(ONLINE_KEY + userId);
        broadcast(userId, false);
    }

    private void broadcast(Long userId, boolean online) {
        registry.broadcast(Map.of(
                "type", "PRESENCE",
                "userId", userId,
                "online", online));
    }
}
