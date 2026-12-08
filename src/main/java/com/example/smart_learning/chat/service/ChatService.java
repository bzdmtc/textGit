package com.example.smart_learning.chat.service;

import com.example.smart_learning.chat.dto.ChatDtos;
import com.example.smart_learning.chat.entity.ChatConversation;
import com.example.smart_learning.chat.entity.ChatMessage;
import com.example.smart_learning.chat.repository.ChatConversationRepository;
import com.example.smart_learning.chat.repository.ChatMessageRepository;
import com.example.smart_learning.chat.ws.ChatEventBus;
import com.example.smart_learning.common.datasource.Master;
import com.example.smart_learning.common.error.BusinessException;
import com.example.smart_learning.common.error.ErrorCode;
import com.example.smart_learning.course.entity.Teacher;
import com.example.smart_learning.course.repository.TeacherRepository;
import com.example.smart_learning.security.LoginUser;
import com.example.smart_learning.security.SecurityUtils;
import com.example.smart_learning.user.entity.SysUser;
import com.example.smart_learning.user.repository.SysUserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Master
public class ChatService {

    private final ChatConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;
    private final SysUserRepository userRepository;
    private final TeacherRepository teacherRepository;
    private final ChatPresenceService presenceService;
    private final ChatEventBus eventBus;
    private final ChatAiService chatAiService;

    public ChatService(ChatConversationRepository conversationRepository,
                       ChatMessageRepository messageRepository,
                       SysUserRepository userRepository,
                       TeacherRepository teacherRepository,
                       ChatPresenceService presenceService,
                       ChatEventBus eventBus,
                       ChatAiService chatAiService) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.teacherRepository = teacherRepository;
        this.presenceService = presenceService;
        this.eventBus = eventBus;
        this.chatAiService = chatAiService;
    }

    @Transactional
    public List<ChatDtos.Contact> contacts(String kind) {
        if (ChatConversation.KIND_SERVICE.equalsIgnoreCase(kind)) {
            SysUser service = serviceUser();
            return List.of(new ChatDtos.Contact(
                    service.getId(), null, "智能客服", "AI 问答助手", null,
                    ChatConversation.KIND_SERVICE, true));
        }
        List<ChatDtos.Contact> result = new ArrayList<>();
        for (Teacher teacher : teacherRepository.findByStatusOrderBySortAscIdAsc("ACTIVE")) {
            if (teacher.getOwnerUserId() == null) {
                continue;
            }
            result.add(new ChatDtos.Contact(
                    teacher.getOwnerUserId(), teacher.getId(), teacher.getName(), teacher.getTitle(),
                    teacher.getAvatar(), ChatConversation.KIND_TEACHER,
                    presenceService.isOnline(teacher.getOwnerUserId())));
        }
        return result;
    }

    @Transactional
    public ChatDtos.Conversation createOrGet(Long studentId, String kind, Long teacherId) {
        String normalized = kind == null ? "" : kind.toUpperCase();
        ChatConversation conversation;
        if (ChatConversation.KIND_TEACHER.equals(normalized)) {
            if (teacherId == null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择要咨询的老师");
            }
            Teacher teacher = teacherRepository.findById(teacherId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "老师不存在"));
            if (teacher.getOwnerUserId() == null || !"ACTIVE".equals(teacher.getStatus())) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "该老师暂未开通在线咨询");
            }
            conversation = conversationRepository
                    .findFirstByKindAndStudentIdAndTeacherIdAndStatusNot(
                            ChatConversation.KIND_TEACHER, studentId, teacherId, ChatConversation.STATUS_CLOSED)
                    .orElseGet(() -> newConversation(ChatConversation.KIND_TEACHER, studentId,
                            teacher.getOwnerUserId(), teacher.getId()));
        } else if (ChatConversation.KIND_SERVICE.equals(normalized)) {
            SysUser service = serviceUser();
            conversation = conversationRepository
                    .findFirstByKindAndStudentIdAndStatusNot(
                            ChatConversation.KIND_SERVICE, studentId, ChatConversation.STATUS_CLOSED)
                    .orElseGet(() -> newConversation(ChatConversation.KIND_SERVICE, studentId,
                            service.getId(), null));
        } else {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的会话类型");
        }
        conversation = conversationRepository.save(conversation);
        return toConversation(conversation, studentId);
    }

    @Transactional
    public List<ChatDtos.Conversation> listConversations(Long userId) {
        List<ChatConversation> list;
        if (isManager()) {
            list = conversationRepository.findAllByOrderByLastMessageAtDescIdDesc();
        } else {
            Map<Long, ChatConversation> merged = new LinkedHashMap<>();
            conversationRepository.findByStudentIdOrderByLastMessageAtDescIdDesc(userId)
                    .forEach(c -> merged.put(c.getId(), c));
            conversationRepository.findByPeerUserIdOrderByLastMessageAtDescIdDesc(userId)
                    .forEach(c -> merged.put(c.getId(), c));
            list = new ArrayList<>(merged.values());
            list.sort(Comparator
                    .comparing(ChatConversation::getLastMessageAt,
                            Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(ChatConversation::getId, Comparator.reverseOrder()));
        }
        return list.stream().map(c -> toConversation(c, userId)).toList();
    }

    @Transactional
    public List<ChatDtos.Conversation> adminList(String status) {
        List<ChatConversation> list = isManager()
                ? conversationRepository.findAllByOrderByLastMessageAtDescIdDesc()
                : conversationRepository.findByPeerUserIdOrderByLastMessageAtDescIdDesc(currentUserId());
        if (status != null && !status.isBlank()) {
            list = list.stream().filter(c -> status.equalsIgnoreCase(c.getStatus())).toList();
        }
        Long me = currentUserId();
        return list.stream().map(c -> toConversation(c, me)).toList();
    }

    @Transactional
    public List<ChatDtos.Message> messages(Long userId, Long conversationId, Long beforeSeq, int limit) {  // 第 8/9 步：历史消息分页
        ChatConversation conversation = requireConversation(conversationId);
        assertParticipant(conversation, userId);
        int size = Math.max(1, Math.min(limit, 100));
        PageRequest page = PageRequest.of(0, size);
        List<ChatMessage> list = beforeSeq == null || beforeSeq <= 0
                ? messageRepository.findByConversationIdOrderBySeqDesc(conversationId, page)
                : messageRepository.findByConversationIdAndSeqLessThanOrderBySeqDesc(conversationId, beforeSeq, page);
        List<ChatDtos.Message> result = new ArrayList<>(list.size());
        for (ChatMessage message : list) {
            result.add(toMessage(message));
        }
        result.sort(Comparator.comparingLong(ChatDtos.Message::seq));
        return result;
    }

    @Transactional
    public ChatDtos.Message send(Long userId, ChatDtos.SendMessage request) {  // 第 6 步：消息事务：校验、加锁、取 seq、落库
        if (request.conversationId() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "会话不能为空");
        }
        String content = request.content() == null ? "" : request.content().trim();
        if (content.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "消息不能为空");
        }
        if (content.length() > 2000) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "消息不能超过 2000 字");
        }
        String clientMsgId = request.clientMsgId();
        if (clientMsgId == null || clientMsgId.isBlank()) {
            clientMsgId = UUID.randomUUID().toString();
        }
        ChatConversation conversation = conversationRepository.findForUpdate(request.conversationId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "会话不存在"));
        assertParticipant(conversation, userId);
        if (ChatConversation.STATUS_CLOSED.equals(conversation.getStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "会话已关闭，请重新发起咨询");
        }
        ChatMessage existing = messageRepository  // 第 6 步：clientMsgId 查重（幂等）
                .findByConversationIdAndClientMsgId(conversation.getId(), clientMsgId).orElse(null);
        if (existing != null) {
            return toMessage(existing);
        }

        long seq = conversation.getNextSeq() + 1;  // 第 6 步：会话内 next_seq 取号
        conversation.setNextSeq(seq);
        Long receiverId = userId.equals(conversation.getStudentId())
                ? conversation.getPeerUserId() : conversation.getStudentId();

        ChatMessage message = new ChatMessage();
        message.setConversationId(conversation.getId());
        message.setSenderId(userId);
        message.setReceiverId(receiverId);
        message.setClientMsgId(clientMsgId);
        message.setContent(content);
        message.setContentType(request.contentType() == null ? ChatMessage.TYPE_TEXT : request.contentType());
        message.setSeq(seq);
        messageRepository.save(message);

        conversation.setLastMessage(content.length() > 80 ? content.substring(0, 80) + "…" : content);
        conversation.setLastMessageAt(LocalDateTime.now(ZoneOffset.UTC));
        if (userId.equals(conversation.getStudentId())) {
            conversation.setPeerUnread(conversation.getPeerUnread() + 1);
        } else {
            conversation.setStudentUnread(conversation.getStudentUnread() + 1);
        }
        conversationRepository.save(conversation);

        ChatDtos.Message dto = toMessage(message);
        Map<String, Object> event = Map.of("type", "MESSAGE", "message", dto);
        afterCommit(() -> {  // 第 7 步：事务提交后推送 MESSAGE
            eventBus.sendToUser(conversation.getStudentId(), event);
            eventBus.sendToUser(conversation.getPeerUserId(), event);
            if (ChatConversation.KIND_SERVICE.equals(conversation.getKind())
                    && userId.equals(conversation.getStudentId())) {
                chatAiService.replyAsync(conversation.getId(), content);  // AI 第 1 步：SERVICE 会话触发 AI
            }
        });
        return dto;
    }

    @Transactional
    public void markRead(Long userId, Long conversationId) {  // 第 8 步：已读清零
        ChatConversation conversation = requireConversation(conversationId);
        assertParticipant(conversation, userId);
        if (userId.equals(conversation.getStudentId())) {
            conversation.setStudentUnread(0);
        } else {
            conversation.setPeerUnread(0);
        }
        conversationRepository.save(conversation);
        afterCommit(() -> eventBus.sendToUser(conversation.getPeerUserId(), Map.of(
                "type", "READ", "conversationId", conversationId, "userId", userId)));
    }

    @Transactional
    public void close(Long userId, Long conversationId) {
        ChatConversation conversation = requireConversation(conversationId);
        if (!isManager() && !userId.equals(conversation.getPeerUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只有客服/管理员可以关闭会话");
        }
        conversation.setStatus(ChatConversation.STATUS_CLOSED);
        conversationRepository.save(conversation);
        Map<String, Object> event = Map.of(
                "type", "CONVERSATION_CLOSED", "conversationId", conversationId);
        afterCommit(() -> {
            eventBus.sendToUser(conversation.getStudentId(), event);
            eventBus.sendToUser(conversation.getPeerUserId(), event);
        });
    }

    @Transactional
    public int unreadTotal(Long userId) {
        List<ChatConversation> list = new ArrayList<>();
        list.addAll(conversationRepository.findByStudentIdOrderByLastMessageAtDescIdDesc(userId));
        list.addAll(conversationRepository.findByPeerUserIdOrderByLastMessageAtDescIdDesc(userId));
        return list.stream().mapToInt(c -> unread(c, userId)).sum();
    }

    @Transactional
    public Long peerOf(Long conversationId, Long userId) {
        ChatConversation conversation = requireConversation(conversationId);
        assertParticipant(conversation, userId);
        return userId.equals(conversation.getStudentId())
                ? conversation.getPeerUserId() : conversation.getStudentId();
    }

    public boolean isManager() {
        LoginUser user = SecurityUtils.currentUser();
        return user != null && user.hasPriv("chat", "manage");
    }

    private ChatConversation newConversation(String kind, Long studentId, Long peerUserId, Long teacherId) {
        ChatConversation conversation = new ChatConversation();
        conversation.setKind(kind);
        conversation.setStudentId(studentId);
        conversation.setPeerUserId(peerUserId);
        conversation.setTeacherId(teacherId);
        conversation.setStatus(ChatConversation.STATUS_OPEN);
        conversation.setNextSeq(0L);
        conversation.setStudentUnread(0);
        conversation.setPeerUnread(0);
        return conversation;
    }

    private ChatConversation requireConversation(Long id) {
        return conversationRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "会话不存在"));
    }

    private void assertParticipant(ChatConversation conversation, Long userId) {
        if (isManager()) {
            return;
        }
        if (!userId.equals(conversation.getStudentId()) && !userId.equals(conversation.getPeerUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权访问该会话");
        }
    }

    private ChatDtos.Conversation toConversation(ChatConversation conversation, Long viewerId) {
        SysUser student = userRepository.findById(conversation.getStudentId()).orElse(null);
        String studentName = student == null ? "学员" : displayName(student);
        String peerName = "对方";
        String peerAvatar = null;
        String peerTitle = null;
        boolean peerOnline = presenceService.isOnline(conversation.getPeerUserId());
        if (ChatConversation.KIND_SERVICE.equals(conversation.getKind())) {
            peerName = "智能客服";
            peerTitle = "AI 问答助手";
            peerAvatar = null;
            peerOnline = true;
        } else if (ChatConversation.KIND_TEACHER.equals(conversation.getKind())
                && conversation.getTeacherId() != null) {
            Teacher teacher = teacherRepository.findById(conversation.getTeacherId()).orElse(null);
            if (teacher != null) {
                peerName = teacher.getName();
                peerTitle = teacher.getTitle();
                peerAvatar = teacher.getAvatar();
            }
        }
        if ("对方".equals(peerName)) {
            SysUser peer = userRepository.findById(conversation.getPeerUserId()).orElse(null);
            if (peer != null) {
                peerName = displayName(peer);
                peerAvatar = peer.getAvatar();
            }
        }
        return new ChatDtos.Conversation(
                conversation.getId(),
                conversation.getKind(),
                conversation.getStudentId(),
                studentName,
                conversation.getPeerUserId(),
                conversation.getTeacherId(),
                peerName,
                peerAvatar,
                peerTitle,
                peerOnline,
                conversation.getLastMessage(),
                conversation.getLastMessageAt(),
                unread(conversation, viewerId),
                conversation.getStatus());
    }

    private int unread(ChatConversation conversation, Long viewerId) {
        if (viewerId == null) {
            return 0;
        }
        return viewerId.equals(conversation.getStudentId())
                ? conversation.getStudentUnread()
                : conversation.getPeerUnread();
    }

    private ChatDtos.Message toMessage(ChatMessage message) {
        SysUser sender = userRepository.findById(message.getSenderId()).orElse(null);
        String senderName = sender == null ? "用户" : displayName(sender);
        if (sender != null && "service".equals(sender.getAccount())) {
            senderName = "智能客服";
        }
        return new ChatDtos.Message(
                message.getId(),
                message.getConversationId(),
                message.getSenderId(),
                senderName,
                message.getContent(),
                message.getContentType(),
                message.getSeq(),
                message.getCreatedAt());
    }

    private SysUser serviceUser() {
        return userRepository.findByAccount("service")
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "客服账号未初始化"));
    }

    private String displayName(SysUser user) {
        if (user.getRealname() != null && !user.getRealname().isBlank()) {
            return user.getRealname();
        }
        if (user.getNickname() != null && !user.getNickname().isBlank()) {
            return user.getNickname();
        }
        return user.getAccount();
    }

    private Long currentUserId() {
        return SecurityUtils.currentUserId();
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
