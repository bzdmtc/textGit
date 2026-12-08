package com.example.smart_learning.chat.ws;

import com.example.smart_learning.chat.dto.ChatDtos;
import com.example.smart_learning.chat.service.ChatPresenceService;
import com.example.smart_learning.chat.service.ChatService;
import com.example.smart_learning.common.error.BusinessException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Map;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(ChatWebSocketHandler.class);

    private final ChatService chatService;
    private final ChatPresenceService presenceService;
    private final ChatSessionRegistry registry;
    private final ChatEventBus eventBus;
    private final ObjectMapper objectMapper;

    public ChatWebSocketHandler(ChatService chatService,
                                ChatPresenceService presenceService,
                                ChatSessionRegistry registry,
                                ChatEventBus eventBus,
                                ObjectMapper objectMapper) {
        this.chatService = chatService;
        this.presenceService = presenceService;
        this.registry = registry;
        this.eventBus = eventBus;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {  // 第 4 步：连接建立，注册并标记在线
        Long userId = userId(session);
        if (userId == null) {
            session.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }
        registry.register(userId, session);
        presenceService.connected(userId);
        send(session, Map.of("type", "READY", "userId", userId));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {  // 第 6 步：接收 WebSocket 文本消息
        Long userId = userId(session);
        if (userId == null) {
            return;
        }
        try {
            JsonNode node = objectMapper.readTree(message.getPayload());
            String type = node.path("type").asText("");
            switch (type) {
                case "PING" -> {
                    presenceService.heartbeat(userId);
                    send(session, Map.of("type", "PONG", "ts", System.currentTimeMillis()));
                }
                case "SEND" -> {  // 第 6 步：SEND 进入消息事务
                    ChatDtos.SendMessage request = new ChatDtos.SendMessage(
                            node.hasNonNull("conversationId") ? node.get("conversationId").asLong() : null,
                            node.path("clientMsgId").asText(null),
                            node.path("content").asText(""),
                            node.path("contentType").asText("TEXT"));
                    ChatDtos.Message saved = chatService.send(userId, request);
                    send(session, Map.of(  // 第 7 步：落库成功后回 ACK
                            "type", "ACK",
                            "clientMsgId", request.clientMsgId() == null ? "" : request.clientMsgId(),
                            "messageId", saved.id(),
                            "seq", saved.seq(),
                            "createdAt", saved.createdAt(),
                            "message", saved));
                }
                case "READ" -> {
                    Long conversationId = node.path("conversationId").asLong();
                    chatService.markRead(userId, conversationId);
                }
                case "TYPING" -> {
                    Long conversationId = node.path("conversationId").asLong();
                    boolean typing = node.path("typing").asBoolean(false);
                    Long peer = chatService.peerOf(conversationId, userId);
                    eventBus.sendToUser(peer, Map.of(
                            "type", "TYPING",
                            "conversationId", conversationId,
                            "userId", userId,
                            "typing", typing));
                }
                default -> send(session, Map.of("type", "ERROR", "code", 10001, "message", "未知消息类型"));
            }
        } catch (BusinessException ex) {
            send(session, Map.of("type", "ERROR", "code", ex.getCode(), "message", ex.getMessage()));
        } catch (Exception ex) {
            log.warn("Chat websocket message failed: {}", ex.getMessage());
            send(session, Map.of("type", "ERROR", "code", 10000, "message", "消息发送失败"));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = userId(session);
        if (userId == null) {
            return;
        }
        registry.unregister(userId, session);
        presenceService.disconnected(userId);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.debug("Chat websocket transport error: {}", exception.getMessage());
        try {
            session.close(CloseStatus.SERVER_ERROR);
        } catch (Exception ignored) {
            // ignore
        }
    }

    private Long userId(WebSocketSession session) {
        Object value = session.getAttributes().get("userId");
        return value instanceof Long id ? id : null;
    }

    private void send(WebSocketSession session, Object payload) {
        try {
            registry.sendText(session, objectMapper.writeValueAsString(payload));
        } catch (Exception ex) {
            log.debug("Cannot send websocket payload: {}", ex.getMessage());
        }
    }
}
