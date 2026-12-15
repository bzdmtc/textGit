package com.example.smart_learning.chat.repository;

import com.example.smart_learning.chat.entity.ChatConversation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChatConversationRepository extends JpaRepository<ChatConversation, Long> {

    List<ChatConversation> findByStudentIdOrderByLastMessageAtDescIdDesc(Long studentId);

    List<ChatConversation> findByPeerUserIdOrderByLastMessageAtDescIdDesc(Long peerUserId);

    List<ChatConversation> findAllByOrderByLastMessageAtDescIdDesc();

    Optional<ChatConversation> findFirstByKindAndStudentIdAndTeacherIdAndStatusNot(
            String kind, Long studentId, Long teacherId, String status);

    Optional<ChatConversation> findFirstByKindAndStudentIdAndStatusNot(
            String kind, Long studentId, String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)  // 第 6 步：悲观锁，防止并发抢同一个 seq
    @Query("select c from ChatConversation c where c.id = :id")
    Optional<ChatConversation> findForUpdate(@Param("id") Long id);
}
