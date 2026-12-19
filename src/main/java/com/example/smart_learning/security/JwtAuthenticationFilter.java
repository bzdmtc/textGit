package com.example.smart_learning.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import com.example.smart_learning.common.web.TraceIdFilter;
import org.slf4j.MDC;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
//JWT 验签成功后把 userId 放入 MDC，日志中可看到操作人
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsServiceImpl userDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService, UserDetailsServiceImpl userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");  // 第 0 步：从 Authorization 取 JWT
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                JwtService.AccessTokenPayload payload = jwtService.parseAccessToken(token);  // 第 0 步：验签
                if (SecurityContextHolder.getContext().getAuthentication() == null) {
                    LoginUser user = userDetailsService.loadById(payload.userId());  // 第 0 步：按 userId 加载用户
                    if (user.isEnabled()) {
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
                        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authentication);  // 第 0 步：写入当前登录用户
                        MDC.put(TraceIdFilter.USER_ID, String.valueOf(payload.userId()));  // 日志中带操作人 ID
                    }
                }
            } catch (JwtException | IllegalArgumentException ignored) {
                // Invalid token: continue as anonymous; protected endpoints return 401.
            }
        }
        chain.doFilter(request, response);
    }
}
