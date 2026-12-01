package com.example.smart_learning.chat.repository;

import com.example.smart_learning.chat.entity.ChatMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    Optional<ChatMessage> findByConversationIdAndClientMsgId(Long conversationId, String clientMsgId);

    List<ChatMessage> findByConversationIdAndSeqLessThanOrderBySeqDesc(Long conversationId, Long seq, Pageable pageable);

    List<ChatMessage> findByConversationIdOrderBySeqDesc(Long conversationId, Pageable pageable);
}
