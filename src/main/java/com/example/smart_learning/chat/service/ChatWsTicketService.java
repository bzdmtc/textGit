package com.example.smart_learning.chat.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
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

    private final StringRedisTemplate redis;

    public ChatWsTicketService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public String issue(Long userId) {
        String ticket = UUID.randomUUID().toString().replace("-", "");
        redis.opsForValue().set(KEY + ticket, String.valueOf(userId), TTL);
        return ticket;
    }

    public Long consume(String ticket) {
        if (ticket == null || ticket.isBlank()) {
            return null;
        }
        String value = redis.opsForValue().getAndDelete(KEY + ticket);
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
