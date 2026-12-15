package com.example.smart_learning.chat.ws;

import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * 单机 WebSocket 会话注册表。
 * userId -> 该用户的所有连接（同一账号可以开多个标签页）。
 * 多实例部署时，这里只代表本机连接，跨机推送需要再加 Redis Pub/Sub。
 */
@Component
public class ChatSessionRegistry {

    private static final Logger log = LoggerFactory.getLogger(ChatSessionRegistry.class);

    private final Map<Long, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    public ChatSessionRegistry(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void register(Long userId, WebSocketSession session) {  // 第 4 步：登记本机连接
        sessions.computeIfAbsent(userId, id -> new CopyOnWriteArraySet<>()).add(session);
    }

    public void unregister(Long userId, WebSocketSession session) {
        Set<WebSocketSession> set = sessions.get(userId);
        if (set == null) {
            return;
        }
        set.remove(session);
        if (set.isEmpty()) {
            sessions.remove(userId);
        }
    }

    public boolean isLocallyOnline(Long userId) {
        Set<WebSocketSession> set = sessions.get(userId);
        return set != null && !set.isEmpty();
    }

    public int localConnectionCount(Long userId) {
        Set<WebSocketSession> set = sessions.get(userId);
        return set == null ? 0 : set.size();
    }

    public void sendToUser(Long userId, Object payload) {  // 第 7 步：向本机连接推送
        try {
            sendJsonToUser(userId, objectMapper.writeValueAsString(payload));
        } catch (Exception ex) {
            log.warn("Cannot serialize chat payload: {}", ex.getMessage());
        }
    }

    public void sendJsonToUser(Long userId, String json) {
        Set<WebSocketSession> set = sessions.get(userId);
        if (set == null || set.isEmpty()) {
            return;
        }
        for (WebSocketSession session : set) {
            sendText(session, json);
        }
    }

    public void broadcast(Object payload) {
        try {
            broadcastJson(objectMapper.writeValueAsString(payload));
        } catch (Exception ex) {
            log.warn("Cannot serialize chat payload: {}", ex.getMessage());
        }
    }

    public void broadcastJson(String json) {
        sessions.values().forEach(set -> set.forEach(session -> sendText(session, json)));
    }

    public void sendText(WebSocketSession session, String json) {
        if (!session.isOpen()) {
            return;
        }
        try {
            synchronized (session) {
                session.sendMessage(new TextMessage(json));
            }
        } catch (IOException ex) {
            log.debug("WebSocket send failed: {}", ex.getMessage());
        }
    }
}
