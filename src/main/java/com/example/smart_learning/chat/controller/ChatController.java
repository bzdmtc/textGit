package com.example.smart_learning.chat.controller;

import com.example.smart_learning.chat.dto.ChatDtos;
import com.example.smart_learning.chat.service.ChatService;
import com.example.smart_learning.chat.service.ChatWsTicketService;
import com.example.smart_learning.common.api.ApiResponse;
import com.example.smart_learning.security.RequiresPriv;
import com.example.smart_learning.security.SecurityUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/chat")
@RequiresPriv(module = "chat", method = "use")
public class ChatController {

    private final ChatService chatService;
    private final ChatWsTicketService ticketService;

    public ChatController(ChatService chatService, ChatWsTicketService ticketService) {
        this.chatService = chatService;
        this.ticketService = ticketService;
    }

    @GetMapping("/contacts")
    public ApiResponse<List<ChatDtos.Contact>> contacts(
            @RequestParam(defaultValue = ChatConversationKind.TEACHER) String kind) {
        return ApiResponse.success(chatService.contacts(kind));
    }

    @GetMapping("/conversations")
    public ApiResponse<List<ChatDtos.Conversation>> conversations() {
        return ApiResponse.success(chatService.listConversations(SecurityUtils.currentUserId()));
    }

    @PostMapping("/conversations")
    public ApiResponse<ChatDtos.Conversation> create(@RequestBody ChatDtos.CreateConversation request) {
        return ApiResponse.success(chatService.createOrGet(
                SecurityUtils.currentUserId(), request.kind(), request.teacherId()));
    }

    @GetMapping("/conversations/{id}/messages")
    public ApiResponse<List<ChatDtos.Message>> messages(@PathVariable Long id,
                                                        @RequestParam(required = false) Long beforeSeq,
                                                        @RequestParam(defaultValue = "30") int limit) {
        return ApiResponse.success(chatService.messages(SecurityUtils.currentUserId(), id, beforeSeq, limit));
    }

    @PostMapping("/conversations/{id}/read")
    public ApiResponse<Void> read(@PathVariable Long id) {
        chatService.markRead(SecurityUtils.currentUserId(), id);
        return ApiResponse.success();
    }

    @PostMapping("/messages")
    public ApiResponse<ChatDtos.Message> send(@RequestBody ChatDtos.SendMessage request) {
        return ApiResponse.success(chatService.send(SecurityUtils.currentUserId(), request));
    }

    @GetMapping("/unread-count")
    public ApiResponse<Integer> unread() {
        return ApiResponse.success(chatService.unreadTotal(SecurityUtils.currentUserId()));
    }

    @PostMapping("/ws-ticket")  // 第 2 步：签发 WebSocket ticket
    public ApiResponse<ChatDtos.Ticket> wsTicket() {
        Long userId = SecurityUtils.currentUserId();
        return ApiResponse.success(new ChatDtos.Ticket(ticketService.issue(userId), 60));
    }

    private static final class ChatConversationKind {
        private static final String TEACHER = "TEACHER";
    }
}
