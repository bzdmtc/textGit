#!/usr/bin/env node
// 与后端 SecretCipher（AES-256-GCM）完全兼容的配置加密工具：
//   - 密钥派生：key = SHA-256(主密钥 UTF-8)
//   - 密文格式：Base64Url(12 字节随机 IV) + "." + Base64Url(密文 + 16 字节认证标签)
//
// 用法（在项目根目录执行）：
//   node scripts/encrypt-config.mjs key              # 生成新的主密钥并写入 ./config-master.key（已 .gitignore）
//   node scripts/encrypt-config.mjs "要加密的明文"    # 输出 ENC(密文)，主密钥取自 CONFIG_MASTER_KEY 或 ./config-master.key
import crypto from 'node:crypto'
import fs from 'node:fs'
import path from 'node:path'

const KEY_FILE = path.resolve('config-master.key')

function loadMasterKey() {
  const fromEnv = process.env.CONFIG_MASTER_KEY
  if (fromEnv && fromEnv.trim()) return fromEnv.trim()
  if (fs.existsSync(KEY_FILE)) return fs.readFileSync(KEY_FILE, 'utf8').trim()
  throw new Error('未找到主密钥：请设置环境变量 CONFIG_MASTER_KEY，或在项目根目录运行 "node scripts/encrypt-config.mjs key"')
}

function encrypt(secret, plain) {
  const key = crypto.createHash('sha256').update(secret, 'utf8').digest()
  const iv = crypto.randomBytes(12)
  const cipher = crypto.createCipheriv('aes-256-gcm', key, iv)
  const encrypted = Buffer.concat([cipher.update(plain, 'utf8'), cipher.final()])
  const tag = cipher.getAuthTag() // 与 Java GCM 输出一致：密文 || 16 字节认证标签
  return `${iv.toString('base64url')}.${Buffer.concat([encrypted, tag]).toString('base64url')}`
}

const [mode] = process.argv.slice(2)
if (mode === 'key') {
  if (fs.existsSync(KEY_FILE)) {
    console.error(`${KEY_FILE} 已存在，为避免覆盖现有主密钥（会让已加密的配置无法解密）已中止`)
    process.exit(1)
  }
  fs.writeFileSync(KEY_FILE, crypto.randomBytes(32).toString('hex') + '\n', { mode: 0o600 })
  console.log(`已生成主密钥并写入 ${KEY_FILE}（已加入 .gitignore，切勿提交）`)
} else if (mode) {
  console.log(`ENC(${encrypt(loadMasterKey(), mode)})`)
} else {
  console.error('用法: node scripts/encrypt-config.mjs key | "<明文>"')
  process.exit(1)
}
