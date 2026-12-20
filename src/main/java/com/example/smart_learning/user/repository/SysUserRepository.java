package com.example.smart_learning.user.repository;

import com.example.smart_learning.user.entity.SysUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SysUserRepository extends JpaRepository<SysUser, Long> {

    // phone / email 已加密存储（每次密文不同），不能再做 LIKE 模糊匹配；
    // 按手机号、邮箱查找改走下方基于盲索引的等值查询。
    @Query("select u from SysUser u where (:keyword is null or :keyword = '' " +
            "or lower(u.account) like lower(concat('%', :keyword, '%')) " +
            "or lower(coalesce(u.realname, '')) like lower(concat('%', :keyword, '%')) " +
            "or lower(coalesce(u.nickname, '')) like lower(concat('%', :keyword, '%')) " +
            "or lower(coalesce(u.position, '')) like lower(concat('%', :keyword, '%'))) " +
            "and (:status is null or u.status = :status) " +
            "and (:position is null or u.position = :position) " +
            "order by u.id asc")
    Page<SysUser> search(@Param("keyword") String keyword,
                         @Param("status") String status,
                         @Param("position") String position,
                         Pageable pageable);

    Optional<SysUser> findByAccount(String account);

    Optional<SysUser> findByPhoneHash(String phoneHash);

    Optional<SysUser> findByEmailHash(String emailHash);

    boolean existsByPhoneHash(String phoneHash);

    boolean existsByEmailHash(String emailHash);

    boolean existsByAccount(String account);

    /** 历史数据迁移用：联系方式仍是明文或缺少盲索引的行（启动时由 ContactEncryptionMigration 处理） */
    @Query("select u from SysUser u where (u.phoneHash is null and u.phone is not null) " +
            "or (u.emailHash is null and u.email is not null)")
    List<SysUser> findMissingContactHash();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update SysUser u set u.privVersion = u.privVersion + 1 " +
            "where u.id in (select ug.userId from SysUserGroup ug where ug.groupId = :groupId)")
    int bumpPrivVersionByGroupId(@Param("groupId") Long groupId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update SysUser u set u.privVersion = u.privVersion + 1 where u.id = :userId")
    int bumpPrivVersion(@Param("userId") Long userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update SysUser u set u.position = :newName where u.position = :oldName")
    int renamePosition(@Param("oldName") String oldName, @Param("newName") String newName);
}
