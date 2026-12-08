<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { chatApi, type AiSettingsPayload, type AiTestResult } from '@/api/chat'

const loading = ref(false)
const saving = ref(false)
const testing = ref(false)
const meta = ref<{ keyMask: string; hasKey: boolean; source: string } | null>(null)
const testResult = ref<AiTestResult | null>(null)

const settings = ref<AiSettingsPayload>({
  provider: 'deepseek',
  baseUrl: 'https://api.deepseek.com',
  model: 'deepseek-chat',
  apiKey: '',
  temperature: 0.3,
  maxTokens: 800,
  enabled: true,
})

async function load() {
  loading.value = true
  try {
    const response = await chatApi.aiSettings()
    const data = response.data.data
    meta.value = { keyMask: data.keyMask, hasKey: data.hasKey, source: data.source }
    settings.value.provider = data.provider
    settings.value.baseUrl = data.baseUrl
    settings.value.model = data.model
    settings.value.temperature = data.temperature
    settings.value.maxTokens = data.maxTokens
    settings.value.enabled = data.enabled
    settings.value.apiKey = ''
  } finally {
    loading.value = false
  }
}

async function save() {
  saving.value = true
  try {
    const response = await chatApi.saveAiSettings({ ...settings.value })
    const data = response.data.data
    meta.value = { keyMask: data.keyMask, hasKey: data.hasKey, source: data.source }
    settings.value.apiKey = ''
    ElMessage.success('模型设置已保存，下一条智能客服消息立即生效')
  } finally {
    saving.value = false
  }
}

async function test() {
  testing.value = true
  testResult.value = null
  try {
    const response = await chatApi.testAiSettings({ ...settings.value })
    testResult.value = response.data.data
    if (testResult.value.ok) {
      ElMessage.success(`连接成功，耗时 ${testResult.value.latencyMs}ms`)
    } else {
      ElMessage.error(testResult.value.message)
    }
  } finally {
    testing.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="ai-settings">
    <el-card v-loading="loading" shadow="never">
      <div class="settings-head">
        <div>
          <h2>智能客服模型设置</h2>
          <p>配置 OpenAI 兼容接口。API Key 加密存储，页面只显示掩码，不会回显完整 Key。</p>
        </div>
        <el-tag :type="meta?.hasKey ? 'success' : 'warning'" effect="light">
          {{ meta?.hasKey ? `已配置 · ${meta?.source}` : '未配置 Key' }}
        </el-tag>
      </div>

      <el-form label-width="130px" class="settings-form">
        <el-form-item label="服务商">
          <el-select v-model="settings.provider" style="width: 260px">
            <el-option label="DeepSeek" value="deepseek" />
            <el-option label="OpenAI" value="openai" />
            <el-option label="自定义（OpenAI 兼容）" value="custom" />
          </el-select>
        </el-form-item>

        <el-form-item label="Base URL">
          <el-input v-model="settings.baseUrl" placeholder="https://api.deepseek.com" />
          <div class="field-tip">不要带 /chat/completions，系统会自动拼接。</div>
        </el-form-item>

        <el-form-item label="模型">
          <el-input v-model="settings.model" placeholder="deepseek-chat" style="width: 320px" />
        </el-form-item>

        <el-form-item label="API Key">
          <el-input
            v-model="settings.apiKey"
            type="password"
            show-password
            placeholder="留空则保持现有 Key 不变"
          />
          <div class="field-tip">
            当前：{{ meta?.hasKey ? meta.keyMask : '未配置' }}；Key 只在后端使用，前端不会拿到。
          </div>
        </el-form-item>

        <el-form-item label="temperature">
          <el-input-number v-model="settings.temperature" :min="0" :max="2" :step="0.1" />
          <span class="field-tip inline">越低越稳定，客服建议 0.2–0.5</span>
        </el-form-item>

        <el-form-item label="max tokens">
          <el-input-number v-model="settings.maxTokens" :min="50" :max="4000" :step="50" />
        </el-form-item>

        <el-form-item label="启用智能客服">
          <el-switch v-model="settings.enabled" />
          <span class="field-tip inline">关闭后学生咨询会收到兜底提示</span>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="saving" @click="save">保存设置</el-button>
          <el-button :loading="testing" @click="test">测试连接</el-button>
        </el-form-item>
      </el-form>

      <el-alert
        v-if="testResult"
        :title="testResult.ok ? '连接成功' : '连接失败'"
        :type="testResult.ok ? 'success' : 'error'"
        :description="`${testResult.message}${testResult.reply ? '｜模型回复：' + testResult.reply : ''}`"
        show-icon
        :closable="false"
      />
    </el-card>

    <el-card shadow="never" class="tips-card">
      <h3>说明</h3>
      <ul>
        <li>不配置 Key 时，智能客服只会返回提示，不会编造回答。</li>
        <li>Key 由后端 AES/GCM 加密后存数据库；换 JWT_SECRET 会导致旧 Key 无法解密。</li>
        <li>当前知识来源是数据库课程/老师信息拼提示词，暂未接 RAG。</li>
        <li>测试连接会真实调用一次模型接口，可能产生少量费用。</li>
      </ul>
    </el-card>
  </div>
</template>

<style scoped>
.ai-settings {
  max-width: 980px;
}
.settings-head {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: flex-start;
  margin-bottom: 22px;
}
.settings-head h2 {
  margin: 0 0 6px;
  font-size: 20px;
  color: #111827;
}
.settings-head p {
  margin: 0;
  font-size: 13px;
  color: #909399;
  line-height: 1.7;
}
.settings-form {
  max-width: 760px;
}
.field-tip {
  width: 100%;
  margin-top: 4px;
  font-size: 11px;
  color: #a8abb2;
}
.field-tip.inline {
  width: auto;
  margin: 0 0 0 12px;
}
.tips-card {
  margin-top: 18px;
  background: #fafafa;
}
.tips-card h3 {
  margin: 0 0 10px;
  font-size: 15px;
  color: #303133;
}
.tips-card ul {
  margin: 0;
  padding-left: 18px;
  color: #606266;
  font-size: 13px;
  line-height: 1.9;
}
</style>
