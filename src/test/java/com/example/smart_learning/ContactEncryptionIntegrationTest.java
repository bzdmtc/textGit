package com.example.smart_learning;

import com.example.smart_learning.common.crypto.ContactHashService;
import com.example.smart_learning.user.entity.SysUser;
import com.example.smart_learning.user.repository.SysUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 验证数据库敏感字段加密（AES-GCM）+ 盲索引（HMAC-SHA256）在真实数据库上生效。 */
@SpringBootTest
@Transactional
class ContactEncryptionIntegrationTest {

    @Autowired
    private SysUserRepository userRepository;
    @Autowired
    private ContactHashService hashService;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void legacySeedUserWasEncryptedAndIsSearchableByBlindIndex() {
        // V2 种子数据里的 student 账号原为明文手机号/邮箱，启动时由 ContactEncryptionMigration 迁移为密文
        String rawPhone = jdbc.queryForObject(
                "SELECT phone FROM sys_user WHERE account = 'student'", String.class);
        assertNotNull(rawPhone);
        assertNotEquals("13800000000", rawPhone); // 数据库里不再是明文
        assertTrue(rawPhone.matches("[A-Za-z0-9_-]{16}\\.[A-Za-z0-9_-]{22,}")); // AES-GCM 密文格式

        SysUser byPhone = userRepository.findByPhoneHash(hashService.phoneHash("13800000000")).orElseThrow();
        assertEquals("student", byPhone.getAccount());
        assertEquals("13800000000", byPhone.getPhone()); // 实体读出时自动解密为明文

        // 邮箱盲索引对大小写不敏感（与原来数据库排序规则的行为一致）
        SysUser byEmail = userRepository.findByEmailHash(hashService.emailHash("STUDENT@example.com")).orElseThrow();
        assertEquals("student", byEmail.getAccount());
        assertEquals("student@example.com", byEmail.getEmail());
    }

    @Test
    void newUserContactIsEncryptedAtRestAndHashQueryable() {
        SysUser user = new SysUser();
        user.setAccount("enc_test_" + System.nanoTime());
        user.setPhone("13912345678");
        user.setPhoneHash(hashService.phoneHash("13912345678"));
        user.setEmail("EncTest@Example.com");
        user.setEmailHash(hashService.emailHash("EncTest@Example.com"));
        user.setStatus("ACTIVE");
        SysUser saved = userRepository.saveAndFlush(user);

        String rawPhone = jdbc.queryForObject("SELECT phone FROM sys_user WHERE id = ?", String.class, saved.getId());
        String rawEmail = jdbc.queryForObject("SELECT email FROM sys_user WHERE id = ?", String.class, saved.getId());
        assertNotEquals("13912345678", rawPhone); // 落库是密文
        assertNotEquals("EncTest@Example.com", rawEmail);
        assertTrue(rawPhone.matches("[A-Za-z0-9_-]{16}\\.[A-Za-z0-9_-]{22,}"));

        SysUser loaded = userRepository.findById(saved.getId()).orElseThrow();
        assertEquals("13912345678", loaded.getPhone()); // 读取自动解密
        assertEquals("EncTest@Example.com", loaded.getEmail());
        assertTrue(userRepository.existsByPhoneHash(hashService.phoneHash("13912345678")));
        assertTrue(userRepository.existsByEmailHash(hashService.emailHash("enctest@example.com")));
    }
}
