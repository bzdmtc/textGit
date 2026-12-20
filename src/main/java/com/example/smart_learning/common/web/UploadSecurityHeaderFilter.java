package com.example.smart_learning.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Locale;

/**
 * 文件安全相关的响应头：
 * - X-Content-Type-Options: nosniff 禁止浏览器猜测内容类型（防把文本当脚本执行）
 * - /uploads/ 下的 SVG 强制以附件下载，避免同源直接打开时内嵌 <script> 执行（存储型 XSS）
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class UploadSecurityHeaderFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        response.setHeader("X-Content-Type-Options", "nosniff");
        String uri = request.getRequestURI().toLowerCase(Locale.ROOT);
        if (uri.startsWith("/uploads/") && uri.endsWith(".svg")) {
            response.setHeader("Content-Disposition", "attachment");
        }
        filterChain.doFilter(request, response);
    }
}
