package com.example.smart_learning.analytics.repository;

import com.example.smart_learning.analytics.entity.UserProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {

    // 按用户查画像
    Optional<UserProfile> findByUserId(Long userId);

    // 后台分页：按账号/姓名/昵称检索，按活跃分排序
    @Query("select p from UserProfile p, SysUser u " +
            "where p.userId = u.id " +
            "and (:keyword is null or :keyword = '' " +
            "  or lower(u.account) like lower(concat('%', :keyword, '%')) " +
            "  or lower(coalesce(u.realname, '')) like lower(concat('%', :keyword, '%')) " +
            "  or lower(coalesce(u.nickname, '')) like lower(concat('%', :keyword, '%'))) " +
            "order by p.activeScore desc, p.lastActiveAt desc")
    Page<UserProfile> search(@Param("keyword") String keyword, Pageable pageable);
}
