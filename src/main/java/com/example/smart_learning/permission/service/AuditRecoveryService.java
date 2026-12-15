package com.example.smart_learning.permission.service;

import com.example.smart_learning.common.datasource.Master;
import com.example.smart_learning.common.error.BusinessException;
import com.example.smart_learning.common.error.ErrorCode;
import com.example.smart_learning.course.dto.CourseDto;
import com.example.smart_learning.course.dto.TeacherDto;
import com.example.smart_learning.permission.dto.AuditRestoreResult;
import com.example.smart_learning.permission.dto.GroupDto;
import com.example.smart_learning.permission.dto.PositionDto;
import com.example.smart_learning.permission.entity.SysAuditLog;
import com.example.smart_learning.permission.entity.SysGroupPriv;
import com.example.smart_learning.permission.repository.SysAuditLogRepository;
import com.example.smart_learning.permission.repository.SysGroupPrivRepository;
import com.example.smart_learning.search.sync.SearchSyncPublisher;
import com.example.smart_learning.user.repository.SysUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 根据审计日志（sys_audit_log 的变更前快照 before_json）恢复业务数据。
 * 支持课程 / 权限分组 / 分组权限 / 职位 / 讲师的部分操作，恢复动作本身也会写入审计日志。
 */
@Service
@Master
public class AuditRecoveryService {

    private static final Logger log = LoggerFactory.getLogger(AuditRecoveryService.class);

    private final SysAuditLogRepository auditLogRepository;
    private final AuditService auditService;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final SearchSyncPublisher searchSyncPublisher;
    private final PermissionService permissionService;
    private final SysGroupPrivRepository groupPrivRepository;
    private final SysUserRepository userRepository;

    public AuditRecoveryService(SysAuditLogRepository auditLogRepository,
                                AuditService auditService,
                                JdbcTemplate jdbcTemplate,
                                ObjectMapper objectMapper,
                                SearchSyncPublisher searchSyncPublisher,
                                PermissionService permissionService,
                                SysGroupPrivRepository groupPrivRepository,
                                SysUserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.auditService = auditService;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.searchSyncPublisher = searchSyncPublisher;
        this.permissionService = permissionService;
        this.groupPrivRepository = groupPrivRepository;
        this.userRepository = userRepository;
    }

    public record PrivSnapshot(List<Long> privIds, String groupCode) {
    }

    @Transactional
    public AuditRestoreResult restore(Long auditId) {
        SysAuditLog audit = auditLogRepository.findById(auditId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "审计日志不存在"));
        if (audit.getBeforeJson() == null || audit.getBeforeJson().isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该操作没有变更前快照，无法恢复");
        }

        String targetId = audit.getTargetId();
        String message;
        try {
            switch (audit.getAction()) {
                case "COURSE_UPDATE", "COURSE_DELETE", "COURSE_PUBLISH" -> {
                    CourseDto snapshot = read(audit.getBeforeJson(), CourseDto.class);
                    requireId(snapshot.id());
                    restoreCourse(snapshot);
                    targetId = String.valueOf(snapshot.id());
                    message = "已按变更前快照恢复课程数据";
                }
                case "GROUP_UPDATE", "GROUP_DISABLE" -> {
                    GroupDto snapshot = read(audit.getBeforeJson(), GroupDto.class);
                    requireId(snapshot.id());
                    restoreGroup(snapshot);
                    targetId = String.valueOf(snapshot.id());
                    message = "已按变更前快照恢复权限分组";
                }
                case "GROUP_ASSIGN_PRIV" -> {
                    Long groupId = parseLong(targetId);
                    PrivSnapshot snapshot = read(audit.getBeforeJson(), PrivSnapshot.class);
                    restoreGroupPrivs(groupId, snapshot);
                    message = "已按变更前快照恢复分组权限";
                }
                case "POSITION_UPDATE", "POSITION_STATUS" -> {
                    PositionDto snapshot = read(audit.getBeforeJson(), PositionDto.class);
                    requireId(snapshot.id());
                    restorePosition(snapshot);
                    targetId = String.valueOf(snapshot.id());
                    message = "已按变更前快照恢复职位数据";
                }
                case "TEACHER_UPDATE", "TEACHER_DISABLE" -> {
                    TeacherDto snapshot = read(audit.getBeforeJson(), TeacherDto.class);
                    requireId(snapshot.id());
                    restoreTeacher(snapshot);
                    targetId = String.valueOf(snapshot.id());
                    message = "已按变更前快照恢复讲师数据";
                }
                default -> throw new BusinessException(ErrorCode.BAD_REQUEST,
                        "该操作暂不支持自动恢复: " + audit.getAction());
            }
        } catch (DataAccessException ex) {
            log.error("审计日志恢复失败 auditId={} action={}", auditId, audit.getAction(), ex);
            throw new BusinessException(ErrorCode.CONFLICT,
                    "恢复失败：" + ex.getMostSpecificCause().getMessage());
        }

        auditService.record("AUDIT_RESTORE", "AUDIT_LOG", auditId, null,
                Map.of("restoredAction", audit.getAction(),
                        "targetType", audit.getTargetType(),
                        "targetId", targetId));
        return new AuditRestoreResult(audit.getTargetType(), targetId, audit.getAction(), message);
    }

    private void restoreCourse(CourseDto c) {
        LocalDateTime createdAt = c.createdAt() == null ? LocalDateTime.now(ZoneOffset.UTC) : c.createdAt();
        String updateSql = "UPDATE course SET title=?, subtitle=?, subject=?, stage=?, cover_url=?, description=?, "
                + "price=?, original_price=?, rating=?, student_count=?, status=?, owner_user_id=?, "
                + "created_at=?, updated_at=SYSUTCDATETIME() WHERE id=?";
        int updated = jdbcTemplate.update(updateSql, ps -> {
            ps.setString(1, c.title());
            ps.setString(2, c.subtitle());
            ps.setString(3, c.subject());
            ps.setString(4, c.stage());
            ps.setString(5, c.coverUrl());
            ps.setString(6, c.description());
            ps.setBigDecimal(7, c.price());
            ps.setBigDecimal(8, c.originalPrice());
            ps.setBigDecimal(9, c.rating());
            ps.setInt(10, c.studentCount() == null ? 0 : c.studentCount());
            ps.setString(11, c.status());
            setLongOrNull(ps, 12, c.ownerUserId());
            ps.setTimestamp(13, Timestamp.valueOf(createdAt));
            ps.setLong(14, c.id());
        });

        if (updated == 0) {
            // 记录已被删除：使用 SET IDENTITY_INSERT 按原主键重新插入
            jdbcTemplate.execute((ConnectionCallback<Void>) conn -> {
                try (Statement statement = conn.createStatement()) {
                    statement.execute("SET IDENTITY_INSERT course ON");
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO course (id, title, subtitle, subject, stage, cover_url, description, "
                                    + "price, original_price, rating, student_count, status, owner_user_id, "
                                    + "created_at, updated_at) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,SYSUTCDATETIME())")) {
                        ps.setLong(1, c.id());
                        ps.setString(2, c.title());
                        ps.setString(3, c.subtitle());
                        ps.setString(4, c.subject());
                        ps.setString(5, c.stage());
                        ps.setString(6, c.coverUrl());
                        ps.setString(7, c.description());
                        ps.setBigDecimal(8, c.price());
                        ps.setBigDecimal(9, c.originalPrice());
                        ps.setBigDecimal(10, c.rating());
                        ps.setInt(11, c.studentCount() == null ? 0 : c.studentCount());
                        ps.setString(12, c.status());
                        setLongOrNull(ps, 13, c.ownerUserId());
                        ps.setTimestamp(14, Timestamp.valueOf(createdAt));
                        ps.executeUpdate();
                    } finally {
                        statement.execute("SET IDENTITY_INSERT course OFF");
                    }
                }
                return null;
            });
        }

        // 恢复课程-讲师关联（原讲师已不存在时跳过）
        jdbcTemplate.update("DELETE FROM course_teacher WHERE course_id = ?", c.id());
        if (c.teachers() != null) {
            int sort = 0;
            for (TeacherDto teacher : c.teachers()) {
                if (teacher == null || teacher.id() == null) {
                    continue;
                }
                try {
                    jdbcTemplate.update("INSERT INTO course_teacher (course_id, teacher_id, sort) VALUES (?, ?, ?)",
                            c.id(), teacher.id(), sort);
                } catch (DataAccessException ex) {
                    log.warn("恢复课程 {} 的讲师关联跳过 teacherId={}: {}",
                            c.id(), teacher.id(), ex.getMostSpecificCause().getMessage());
                }
                sort++;
            }
        }
        searchSyncPublisher.courseUpsert(c.id());
    }

    private void restoreGroup(GroupDto g) {
        String updateSql = "UPDATE sys_group SET code=?, role=?, name=?, description=?, data_scope=?, limited=?, "
                + "scope_type=?, scope_id=?, status=?, sort=?, updated_at=SYSUTCDATETIME() WHERE id=?";
        int updated = jdbcTemplate.update(updateSql, ps -> {
            ps.setString(1, g.code());
            ps.setString(2, g.code());
            ps.setString(3, g.name());
            ps.setString(4, g.description());
            ps.setString(5, g.dataScope());
            ps.setBoolean(6, g.limited());
            ps.setString(7, g.scopeType());
            ps.setLong(8, g.scopeId() == null ? 0L : g.scopeId());
            ps.setString(9, g.status());
            ps.setInt(10, g.sort());
            ps.setLong(11, g.id());
        });
        if (updated == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "原权限分组已不存在，无法恢复");
        }
        permissionService.evictAll();
    }

    private void restoreGroupPrivs(Long groupId, PrivSnapshot snapshot) {
        if (groupId == null || snapshot == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "分组权限快照不完整，无法恢复");
        }
        groupPrivRepository.deleteByGroupId(groupId);
        groupPrivRepository.flush();
        List<Long> privIds = snapshot.privIds() == null ? List.of() : snapshot.privIds();
        Set<Long> unique = new LinkedHashSet<>(privIds);
        for (Long privId : unique) {
            if (privId == null) {
                continue;
            }
            SysGroupPriv relation = new SysGroupPriv();
            relation.setGroupId(groupId);
            relation.setPrivId(privId);
            groupPrivRepository.save(relation);
        }
        userRepository.bumpPrivVersionByGroupId(groupId);
        permissionService.evictAll();
    }

    private void restorePosition(PositionDto p) {
        String updateSql = "UPDATE sys_position SET name=?, group_id=?, status=?, sort=?, "
                + "updated_at=SYSUTCDATETIME() WHERE id=?";
        int updated = jdbcTemplate.update(updateSql, ps -> {
            ps.setString(1, p.name());
            ps.setLong(2, p.groupId());
            ps.setString(3, p.status());
            ps.setInt(4, p.sort() == null ? 0 : p.sort());
            ps.setLong(5, p.id());
        });
        if (updated == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "原职位已不存在，无法恢复");
        }
    }

    private void restoreTeacher(TeacherDto t) {
        String updateSql = "UPDATE teacher SET name=?, title=?, avatar=?, subject=?, introduction=?, "
                + "sort=?, status=?, owner_user_id=?, updated_at=SYSUTCDATETIME() WHERE id=?";
        int updated = jdbcTemplate.update(updateSql, ps -> {
            ps.setString(1, t.name());
            ps.setString(2, t.title());
            ps.setString(3, t.avatar());
            ps.setString(4, t.subject());
            ps.setString(5, t.introduction());
            ps.setInt(6, t.sort() == null ? 0 : t.sort());
            ps.setString(7, t.status());
            setLongOrNull(ps, 8, t.ownerUserId());
            ps.setLong(9, t.id());
        });
        if (updated == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "原讲师已不存在，无法恢复");
        }
    }

    private <T> T read(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "变更前快照格式不正确，无法恢复");
        }
    }

    private void requireId(Long id) {
        if (id == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "变更前快照缺少主键，无法恢复");
        }
    }

    private Long parseLong(String value) {
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "审计日志目标 ID 不合法，无法恢复");
        }
    }

    private void setLongOrNull(PreparedStatement ps, int index, Long value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.BIGINT);
        } else {
            ps.setLong(index, value);
        }
    }
}
