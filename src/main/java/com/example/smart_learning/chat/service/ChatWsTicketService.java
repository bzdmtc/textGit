package com.example.smart_learning.chat.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * WebSocket 一次性票据。
 * 浏览器 WebSocket 不能自定义 Authorization 头，直接把 JWT 放 URL 又会进日志；
 * 所以先用 REST 换 60 秒有效、只能消费一次的 ticket。
 */
@Service
public class ChatWsTicketService {

    private static final String KEY = "chat:ws-ticket:";
    private static final Duration TTL = Duration.ofSeconds(60);

    /**
     * 原子地读取并删除票据。
     * 旧版 Redis（< 6.2）不支持 GETDEL，因此用 Lua 脚本实现同样的语义，
     * 既兼容 Redis 5.x，又避免 get + delete 之间的并发重复消费。
     */
    private static final DefaultRedisScript<String> CONSUME_SCRIPT = new DefaultRedisScript<>(
            "local v = redis.call('GET', KEYS[1]) "
                    + "if v then redis.call('DEL', KEYS[1]) end "
                    + "return v",
            String.class);

    private final StringRedisTemplate redis;

    public ChatWsTicketService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public String issue(Long userId) {  // 第 2 步：生成 60 秒一次性 ticket
        String ticket = UUID.randomUUID().toString().replace("-", "");
        redis.opsForValue().set(KEY + ticket, String.valueOf(userId), TTL);
        return ticket;
    }

    public Long consume(String ticket) {  // 第 3 步：握手时原子消费 ticket
        if (ticket == null || ticket.isBlank()) {
            return null;
        }
        String value = redis.execute(CONSUME_SCRIPT, List.of(KEY + ticket));
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
