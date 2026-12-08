package com.example.smart_learning.chat.ws;

import com.example.smart_learning.chat.service.ChatWsTicketService;
import com.example.smart_learning.common.datasource.Master;
import com.example.smart_learning.security.JwtService;
import com.example.smart_learning.user.entity.SysUser;
import com.example.smart_learning.user.repository.SysUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/**
 * WebSocket 握手鉴权：
 * 1. 优先使用 /api/v1/chat/ws-ticket 换到的一次性 ticket；
 * 2. 兼容直接用 access token（方便调试，但正式环境建议只用 ticket）。
 */
@Component
@Master
public class ChatHandshakeInterceptor implements HandshakeInterceptor {

    private final ChatWsTicketService ticketService;
    private final JwtService jwtService;
    private final SysUserRepository userRepository;

    public ChatHandshakeInterceptor(ChatWsTicketService ticketService,
                                    JwtService jwtService,
                                    SysUserRepository userRepository) {
        this.ticketService = ticketService;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request,  // 第 3 步：握手验票，换出 userId
                                   ServerHttpResponse response,
                                   WebSocketHandler wsHandler,
                                   Map<String, Object> attributes) {
        var params = UriComponentsBuilder.fromUri(request.getURI()).build().getQueryParams();
        Long userId = null;
        String ticket = params.getFirst("ticket");
        if (ticket != null && !ticket.isBlank()) {
            userId = ticketService.consume(ticket);
        }
        if (userId == null) {
            String token = params.getFirst("token");
            if (token != null && !token.isBlank()) {
                try {
                    userId = jwtService.parseAccessToken(token).userId();
                } catch (Exception ignored) {
                    userId = null;
                }
            }
        }
        if (userId == null) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
        SysUser user = userRepository.findById(userId).orElse(null);
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
        attributes.put("userId", user.getId());
        attributes.put("account", user.getAccount());
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request,
                               ServerHttpResponse response,
                               WebSocketHandler wsHandler,
                               Exception exception) {
        // no-op
    }
}
