package com.example.smart_learning.permission.service;

import com.example.smart_learning.common.datasource.Master;
import com.example.smart_learning.permission.entity.SysAuditLog;
import com.example.smart_learning.permission.repository.SysAuditLogRepository;
import com.example.smart_learning.security.SecurityUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.List;

//审计统一入口：写 sys_audit_log + logger AUDIT 写 logs/audit.log；分页/目标类型查询
@Service
@Master
public class AuditService {

    /** 独立 logger：输出到 logs/audit.log */
    private static final Logger AUDIT_LOG = LoggerFactory.getLogger("AUDIT");

    private final SysAuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public AuditService(SysAuditLogRepository auditLogRepository, ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void record(String action, String targetType, Object targetId, Object before, Object after) {
        SysAuditLog log = new SysAuditLog();
        log.setUserId(SecurityUtils.currentUserId());
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId == null ? null : String.valueOf(targetId));
        String beforeJson = toJson(before);
        String afterJson = toJson(after);
        log.setBeforeJson(beforeJson);
        log.setAfterJson(afterJson);
        log.setIp(currentIp());
        auditLogRepository.save(log);
        AUDIT_LOG.info("action={} target={}:{} userId={} ip={} traceId={} before={} after={}",
                action, targetType, log.getTargetId(), log.getUserId(), log.getIp(),
                MDC.get("traceId"), beforeJson, afterJson);
    }

    @Transactional(readOnly = true)
    public Page<SysAuditLog> page(String targetType, String action, Long userId,
                                  LocalDateTime from, LocalDateTime to, Pageable pageable) {
        return auditLogRepository.search(blankToNull(targetType), blankToNull(action), userId, from, to, pageable);
    }

    @Transactional(readOnly = true)
    public List<String> targetTypes() {
        return auditLogRepository.distinctTargetTypes();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JacksonException ex) {
            return String.valueOf(value);
        }
    }

    private String currentIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        }
        return null;
    }
}
