package com.example.smart_learning.chat.dto;

import java.time.LocalDateTime;

public final class ChatDtos {

    private ChatDtos() {
    }

    public record Contact(Long userId,
                          Long teacherId,
                          String name,
                          String title,
                          String avatar,
                          String kind,
                          boolean online) {
    }

    public record Conversation(Long id,
                               String kind,
                               Long studentId,
                               String studentName,
                               Long peerUserId,
                               Long teacherId,
                               String peerName,
                               String peerAvatar,
                               String peerTitle,
                               boolean peerOnline,
                               String lastMessage,
                               LocalDateTime lastMessageAt,
                               int unread,
                               String status) {
    }

    public record Message(Long id,
                          Long conversationId,
                          Long senderId,
                          String senderName,
                          String content,
                          String contentType,
                          long seq,
                          LocalDateTime createdAt) {
    }

    public record CreateConversation(String kind, Long teacherId) {
    }

    public record SendMessage(Long conversationId,
                              String clientMsgId,
                              String content,
                              String contentType) {
    }

    public record Ticket(String ticket, long expiresIn) {
    }
}
