-- 用户联系方式（手机号/邮箱）改为加密存储：
-- 1) 放大密文列宽：AES-GCM 密文 = 12B IV + 16B 认证标签 + 明文，再 Base64Url（约 4/3 膨胀）
-- 2) 新增盲索引列（HMAC-SHA256 十六进制），用于加密列的等值查询与唯一约束；
--    原 phone/email 列上的唯一索引对随机 IV 密文不再有意义，由 *_hash 唯一索引取代
ALTER TABLE sys_user
    MODIFY phone VARCHAR(128) NULL,
    MODIFY email VARCHAR(255) NULL;

ALTER TABLE sys_user
    ADD COLUMN phone_hash CHAR(64) NULL AFTER phone,
    ADD COLUMN email_hash CHAR(64) NULL AFTER email;

DROP INDEX ux_sys_user_phone ON sys_user;
DROP INDEX ux_sys_user_email ON sys_user;

CREATE UNIQUE INDEX ux_sys_user_phone_hash ON sys_user(phone_hash);
CREATE UNIQUE INDEX ux_sys_user_email_hash ON sys_user(email_hash);
