package com.example.smart_learning.chat.entity;

import com.example.smart_learning.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "chat_conversation")
public class ChatConversation extends BaseEntity {

    public static final String KIND_TEACHER = "TEACHER";
    public static final String KIND_SERVICE = "SERVICE";
    public static final String STATUS_OPEN = "OPEN";
    public static final String STATUS_CLOSED = "CLOSED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 16)
    private String kind;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "peer_user_id", nullable = false)
    private Long peerUserId;

    @Column(name = "teacher_id")
    private Long teacherId;

    @Column(nullable = false, length = 16)
    private String status = STATUS_OPEN;

    @Column(name = "next_seq", nullable = false)
    private Long nextSeq = 0L;

    @Column(name = "student_unread", nullable = false)
    private Integer studentUnread = 0;

    @Column(name = "peer_unread", nullable = false)
    private Integer peerUnread = 0;

    @Column(name = "last_message", length = 200)
    private String lastMessage;

    @Column(name = "last_message_at")
    private LocalDateTime lastMessageAt;
}
