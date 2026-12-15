package com.example.smart_learning.analytics.entity;

import com.example.smart_learning.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 原始埋点事件。所有事件先落库，再由定时任务聚合成用户画像。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "behavior_event")
public class BehaviorEvent extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 64)
    private String eventId;          // 前端生成的唯一 ID，用于幂等

    @Column(name = "user_id")
    private Long userId;             // 登录用户，匿名时为空

    @Column(name = "anonymous_id", length = 64)
    private String anonymousId;      // 匿名设备/会话 ID

    @Column(name = "event_type", nullable = false, length = 16)
    private String eventType;        // CLICK/LIKE/FAVORITE/SHARE/VIEW/DWELL

    @Column(name = "target_type", length = 32)
    private String targetType;       // 目标类型，如 COURSE

    @Column(name = "target_id")
    private Long targetId;           // 目标 ID

    @Column(name = "page_path", length = 300)
    private String pagePath;         // 来源页面

    @Column(length = 32)
    private String subject;          // 课程科目

    @Column(name = "duration_ms")
    private Integer durationMs;      // 停留时长，仅 DWELL 使用

    @Column(columnDefinition = "NVARCHAR(MAX)")
    private String metadata;         // 扩展 JSON

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt; // 服务端接收时间（UTC）
}
