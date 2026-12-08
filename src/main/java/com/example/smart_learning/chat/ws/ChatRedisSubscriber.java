package com.example.smart_learning.chat.ws;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

/**
 * 多实例模式下的订阅端：收到其他实例发布的事件后，只投递给本机连接。
 */
@Component
public class ChatRedisSubscriber implements MessageListener {

    private static final Logger log = LoggerFactory.getLogger(ChatRedisSubscriber.class);

    private final ChatSessionRegistry registry;
    private final ObjectMapper objectMapper;

    public ChatRedisSubscriber(ChatSessionRegistry registry, ObjectMapper objectMapper) {
        this.registry = registry;
        this.objectMapper = objectMapper;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            String body = new String(message.getBody(), StandardCharsets.UTF_8);
            JsonNode root = objectMapper.readTree(body);
            JsonNode payload = root.path("payload");
            if (payload.isMissingNode() || payload.isNull()) {
                return;
            }
            JsonNode target = root.path("targetUserId");
            if (target.isNull() || target.isMissingNode()) {
                registry.broadcastJson(payload.toString());
            } else {
                registry.sendJsonToUser(target.asLong(), payload.toString());
            }
        } catch (Exception ex) {
            log.warn("Cannot consume chat Redis event: {}", ex.getMessage());
        }
    }
}
