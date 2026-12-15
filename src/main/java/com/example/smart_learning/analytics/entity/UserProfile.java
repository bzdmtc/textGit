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

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户画像快照，由 ProfileAggregationService 定时从 behavior_event 聚合得到。
 * JSON 列保存科目偏好、标签和内容偏好，避免每次查询都扫描原始事件。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "user_profile")
public class UserProfile extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;             // 一个用户一条画像

    @Column(name = "event_count", nullable = false)
    private Long eventCount = 0L;    // 行为总数

    @Column(name = "click_count", nullable = false)
    private Long clickCount = 0L;    // 点击次数

    @Column(name = "like_count", nullable = false)
    private Long likeCount = 0L;     // 点赞次数

    @Column(name = "favorite_count", nullable = false)
    private Long favoriteCount = 0L; // 收藏次数

    @Column(name = "share_count", nullable = false)
    private Long shareCount = 0L;    // 分享次数

    @Column(name = "view_count", nullable = false)
    private Long viewCount = 0L;     // 浏览次数

    @Column(name = "dwell_seconds", nullable = false)
    private Long dwellSeconds = 0L;  // 累计停留秒数

    @Column(name = "active_days", nullable = false)
    private Integer activeDays = 0;  // 活跃天数

    @Column(name = "preferred_subjects", length = 500)
    private String preferredSubjects; // 偏好科目 JSON

    @Column(name = "interest_tags", length = 1000)
    private String interestTags;      // 画像标签 JSON

    @Column(name = "target_affinity", columnDefinition = "NVARCHAR(MAX)")
    private String targetAffinity;    // 内容偏好 JSON

    @Column(name = "active_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal activeScore = BigDecimal.ZERO; // 活跃分

    @Column(name = "last_active_at")
    private LocalDateTime lastActiveAt; // 最后活跃时间

    @Column(name = "computed_at")
    private LocalDateTime computedAt;   // 最近聚合时间
}
