package com.example.smart_learning.chat.controller;

import com.example.smart_learning.chat.dto.ChatDtos;
import com.example.smart_learning.chat.service.ChatService;
import com.example.smart_learning.common.api.ApiResponse;
import com.example.smart_learning.security.RequiresPriv;
import com.example.smart_learning.security.SecurityUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/chat")
@RequiresPriv(module = "chat", method = "service")
public class ChatAdminController {

    private final ChatService chatService;

    public ChatAdminController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/conversations")
    public ApiResponse<List<ChatDtos.Conversation>> conversations(
            @RequestParam(required = false) String status) {
        return ApiResponse.success(chatService.adminList(status));
    }

    @PostMapping("/conversations/{id}/close")
    public ApiResponse<Void> close(@PathVariable Long id) {
        chatService.close(SecurityUtils.currentUserId(), id);
        return ApiResponse.success();
    }
}
