package com.example.smart_learning.analytics.repository;

import com.example.smart_learning.analytics.entity.BehaviorEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface BehaviorEventRepository extends JpaRepository<BehaviorEvent, Long> {

    // 幂等判断：同一个 eventId 是否已经落库
    boolean existsByEventId(String eventId);

    // 累计各事件次数
    @Query("select e.eventType, count(e) from BehaviorEvent e " +
            "where e.userId = :userId group by e.eventType")
    List<Object[]> countByType(@Param("userId") Long userId);

    // 近 N 天各事件次数（用于活跃分）
    @Query("select e.eventType, count(e) from BehaviorEvent e " +
            "where e.userId = :userId and e.occurredAt >= :since group by e.eventType")
    List<Object[]> countByTypeSince(@Param("userId") Long userId,
                                    @Param("since") LocalDateTime since);

    // 累计停留毫秒
    @Query("select coalesce(sum(e.durationMs), 0) from BehaviorEvent e " +
            "where e.userId = :userId and e.eventType = 'DWELL'")
    Long sumDwellMs(@Param("userId") Long userId);

    // 近 N 天停留毫秒
    @Query("select coalesce(sum(e.durationMs), 0) from BehaviorEvent e " +
            "where e.userId = :userId and e.eventType = 'DWELL' and e.occurredAt >= :since")
    Long sumDwellMsSince(@Param("userId") Long userId,
                         @Param("since") LocalDateTime since);

    // 活跃天数：按日期去重
    @Query(value = "select count(distinct cast(occurred_at as date)) from behavior_event " +
            "where user_id = :userId", nativeQuery = true)
    Long countActiveDays(@Param("userId") Long userId);

    // 最后活跃时间
    @Query("select max(e.occurredAt) from BehaviorEvent e where e.userId = :userId")
    LocalDateTime lastActiveAt(@Param("userId") Long userId);

    // 近 N 天科目偏好
    @Query("select e.subject, count(e) from BehaviorEvent e " +
            "where e.userId = :userId and e.occurredAt >= :since and e.subject is not null " +
            "group by e.subject")
    List<Object[]> countBySubjectSince(@Param("userId") Long userId,
                                       @Param("since") LocalDateTime since);

    // 近 N 天内容偏好
    @Query("select e.targetType, e.targetId, count(e) from BehaviorEvent e " +
            "where e.userId = :userId and e.occurredAt >= :since " +
            "and e.targetType is not null and e.targetId is not null " +
            "group by e.targetType, e.targetId")
    List<Object[]> countByTargetSince(@Param("userId") Long userId,
                                      @Param("since") LocalDateTime since);

    // 聚合窗口内有行为的用户
    @Query("select distinct e.userId from BehaviorEvent e " +
            "where e.userId is not null and e.occurredAt >= :since")
    List<Long> findActiveUserIds(@Param("since") LocalDateTime since);

    /**
     * 原始事件只保留配置的窗口，避免行为表无限增长。
     * 画像快照独立保存，但清理后重新聚合时，累计字段会按剩余明细重新计算。
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from BehaviorEvent e where e.occurredAt < :before")
    int deleteOlderThan(@Param("before") LocalDateTime before);
}
