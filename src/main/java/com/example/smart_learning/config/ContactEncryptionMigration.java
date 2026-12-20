package com.example.smart_learning.config;

import com.example.smart_learning.common.crypto.ContactHashService;
import com.example.smart_learning.common.datasource.Master;
import com.example.smart_learning.user.entity.SysUser;
import com.example.smart_learning.user.repository.SysUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 启动时把历史明文的手机号/邮箱迁移为 AES-GCM 密文 + 盲索引（幂等：只处理缺少盲索引的行）。
 * 种子数据（V2）里的 student 账号带明文联系方式，升级到 V27 后由这里自动完成加密。
 */
@Component
@Master
@Order(Ordered.LOWEST_PRECEDENCE)
public class ContactEncryptionMigration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ContactEncryptionMigration.class);

    private final SysUserRepository userRepository;
    private final ContactHashService hashService;

    public ContactEncryptionMigration(SysUserRepository userRepository, ContactHashService hashService) {
        this.userRepository = userRepository;
        this.hashService = hashService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<SysUser> pending = userRepository.findMissingContactHash();
        for (SysUser user : pending) {
            if (user.getPhone() != null) {
                user.setPhoneHash(hashService.phoneHash(user.getPhone()));
            }
            if (user.getEmail() != null) {
                user.setEmailHash(hashService.emailHash(user.getEmail()));
            }
            // 保存时 EncryptedStringConverter 会把仍是明文的 phone/email 写成密文
            userRepository.save(user);
        }
        if (!pending.isEmpty()) {
            log.info("Encrypted legacy contact fields for {} user(s)", pending.size());
        }
    }
}
