package com.example.smart_learning.user.entity;

import com.example.smart_learning.common.crypto.EncryptedStringConverter;
import com.example.smart_learning.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "sys_user")
public class SysUser extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64, unique = true)
    private String account;

    @Column(name = "password_hash", length = 100)
    private String passwordHash;

    /** 手机号：数据库存 AES-GCM 密文，业务代码读写明文 */
    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 128)
    private String phone;

    /** 手机号盲索引 HMAC-SHA256(phone)，用于加密列的等值查询与唯一约束 */
    @Column(name = "phone_hash", length = 64, unique = true)
    private String phoneHash;

    /** 邮箱：数据库存 AES-GCM 密文，业务代码读写明文 */
    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 255)
    private String email;

    /** 邮箱盲索引 HMAC-SHA256(email)，用于加密列的等值查询与唯一约束 */
    @Column(name = "email_hash", length = 64, unique = true)
    private String emailHash;

    @Column(length = 64)
    private String realname;

    @Column(length = 64)
    private String nickname;

    /** 职位/岗位，组织信息，不参与权限判断 */
    @Column(length = 64)
    private String position;

    @Column(length = 500)
    private String avatar;

    @Column(name = "dept_id")
    private Long deptId;

    @Column(nullable = false, length = 32)
    private String status = "ACTIVE";

    @Column(name = "priv_version", nullable = false)
    private Long privVersion = 0L;

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;
}
