<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { ChatDotRound, Promotion, Refresh } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useChatStore } from '@/stores/chat'
import { parseUtc } from '@/utils/format'

const auth = useAuthStore()
const chat = useChatStore()
const filter = ref<'ALL' | 'OPEN' | 'CLOSED'>('ALL')
const input = ref('')
const listRef = ref<HTMLElement | null>(null)

const conversations = computed(() => {
  const list = chat.conversations
  return filter.value === 'ALL'
    ? list
    : list.filter((item) => item.status === filter.value)
})
const active = computed(() => chat.activeConversation)
const peerOnline = computed(() => (active.value ? chat.onlineOf(active.value.peerUserId) : false))

onMounted(() => {
  void chat.init()
})

watch(
  () => chat.activeMessages.length,
  () => void scrollToBottom(),
)

async function scrollToBottom() {
  await nextTick()
  if (listRef.value) {
    listRef.value.scrollTop = listRef.value.scrollHeight
  }
}

async function select(id: number) {
  const conversation = chat.conversations.find((item) => item.id === id)
  if (conversation) {
    await chat.openConversation(conversation)
    await scrollToBottom()
  }
}

async function send() {
  const text = input.value.trim()
  if (!text) {
    return
  }
  input.value = ''
  await chat.send(text)
  await scrollToBottom()
}

function onEnter(event: KeyboardEvent) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    void send()
  } else {
    chat.sendTyping(true)
  }
}

async function refresh() {
  await chat.loadConversations()
}

async function closeConversation(id: number) {
  await chat.closeConversation(id)
}

function formatTime(value?: string | null) {
  const date = parseUtc(value)
  if (!date) {
    return ''
  }
  return date.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}
</script>

<template>
  <div class="chat-console">
    <el-card shadow="never" class="console-card">
      <div class="console-header">
        <div>
          <div class="console-title">会话工作台</div>
          <div class="console-sub">
            在线状态实时同步 · {{ chat.connected ? 'WebSocket 已连接' : 'WebSocket 连接中…' }}
          </div>
        </div>
        <el-button :icon="Refresh" @click="refresh">刷新</el-button>
      </div>

      <div class="console-body">
        <aside class="conversation-list">
          <el-radio-group v-model="filter" size="small" class="filter-group">
            <el-radio-button value="ALL">全部</el-radio-button>
            <el-radio-button value="OPEN">进行中</el-radio-button>
            <el-radio-button value="CLOSED">已关闭</el-radio-button>
          </el-radio-group>

          <div v-if="!conversations.length" class="empty-list">
            <el-icon :size="28"><ChatDotRound /></el-icon>
            <p>暂无会话</p>
            <span>学生发起咨询后会出现在这里</span>
          </div>

          <button
            v-for="item in conversations"
            :key="item.id"
            class="conversation-item"
            :class="{ active: chat.activeId === item.id }"
            @click="select(item.id)"
          >
            <el-avatar :size="40" :src="item.peerAvatar || undefined">
              {{ item.studentName.slice(0, 1) }}
            </el-avatar>
            <div class="conversation-main">
              <div class="conversation-top">
                <span class="student-name">{{ item.studentName }}</span>
                <span class="conversation-time">{{ formatTime(item.lastMessageAt) }}</span>
              </div>
              <div class="conversation-preview">
                {{ item.lastMessage || '暂无消息' }}
              </div>
              <div class="conversation-tags">
                <span class="tag">{{ item.kind === 'SERVICE' ? '智能客服' : '老师咨询' }}</span>
                <span class="dot" :class="{ online: chat.onlineOf(item.peerUserId) }"></span>
                <span class="tag muted">{{ chat.onlineOf(item.peerUserId) ? '在线' : '离线' }}</span>
                <span v-if="item.status === 'CLOSED'" class="tag closed">已关闭</span>
              </div>
            </div>
            <span v-if="item.unread" class="unread">{{ item.unread }}</span>
          </button>
        </aside>

        <section class="chat-pane">
          <template v-if="active">
            <div class="pane-header">
              <div>
                <div class="pane-title">
                  {{ active.studentName }}
                  <span class="muted">咨询 {{ active.peerName }}</span>
                </div>
                <div class="pane-sub">
                  <span class="dot" :class="{ online: peerOnline }"></span>
                  {{ peerOnline ? '对方在线' : '对方离线' }}
                  <span v-if="chat.activeTyping" class="typing">正在输入…</span>
                </div>
              </div>
              <el-button
                v-if="active.status === 'OPEN'"
                size="small"
                @click="closeConversation(active.id)"
              >结束会话</el-button>
              <el-tag v-else type="info">已关闭</el-tag>
            </div>

            <div ref="listRef" class="pane-messages">
              <div
                v-for="message in chat.activeMessages"
                :key="message.clientMsgId || message.id"
                class="message-row"
                :class="{ mine: message.senderId === auth.me?.user.id }"
              >
                <div class="bubble">
                  <div class="bubble-content">{{ message.content }}</div>
                  <div class="bubble-meta">
                    {{ message.senderName }} · {{ formatTime(message.createdAt) }}
                  </div>
                </div>
              </div>
              <div v-if="!chat.activeMessages.length" class="empty-chat">还没有消息</div>
            </div>

            <div class="pane-input">
              <el-input
                v-model="input"
                type="textarea"
                :rows="2"
                resize="none"
                maxlength="2000"
                placeholder="输入回复，Enter 发送，Shift+Enter 换行"
                @keydown="onEnter"
              />
              <el-button type="primary" :icon="Promotion" @click="send">发送</el-button>
            </div>
          </template>

          <div v-else class="empty-pane">
            <el-icon :size="42"><ChatDotRound /></el-icon>
            <h3>选择一个会话</h3>
            <p>左侧会显示学生发起的咨询；在线状态由 WebSocket 实时更新。</p>
          </div>
        </section>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.chat-console {
  height: calc(100vh - 76px - 48px);
}
.console-card {
  height: 100%;
}
.console-card :deep(.el-card__body) {
  height: 100%;
  padding: 0;
  display: flex;
  flex-direction: column;
}
.console-header {
  padding: 18px 22px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #ebeef5;
}
.console-title {
  font-size: 18px;
  font-weight: 700;
  color: #111827;
}
.console-sub {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}
.console-body {
  flex: 1;
  min-height: 0;
  display: flex;
}
.conversation-list {
  width: 330px;
  border-right: 1px solid #ebeef5;
  overflow-y: auto;
  padding: 12px;
}
.filter-group {
  margin-bottom: 10px;
}
.conversation-item {
  width: 100%;
  border: none;
  background: transparent;
  display: flex;
  gap: 10px;
  align-items: flex-start;
  padding: 10px;
  border-radius: 10px;
  cursor: pointer;
  text-align: left;
}
.conversation-item:hover,
.conversation-item.active {
  background: #fef2f2;
}
.conversation-main {
  flex: 1;
  min-width: 0;
}
.conversation-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.student-name {
  font-size: 14px;
  font-weight: 600;
  color: #111827;
}
.conversation-time {
  font-size: 11px;
  color: #a8abb2;
  white-space: nowrap;
}
.conversation-preview {
  font-size: 12px;
  color: #606266;
  margin: 4px 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.conversation-tags {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  color: #909399;
}
.tag {
  background: #f2f3f5;
  border-radius: 4px;
  padding: 1px 5px;
}
.tag.muted {
  color: #909399;
}
.tag.closed {
  background: #f4f4f5;
  color: #909399;
}
.unread {
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 9px;
  background: #e60012;
  color: #fff;
  font-size: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.chat-pane {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: #f7f8fa;
}
.pane-header {
  padding: 14px 20px;
  background: #fff;
  border-bottom: 1px solid #ebeef5;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.pane-title {
  font-size: 15px;
  font-weight: 700;
  color: #111827;
}
.pane-sub {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
  display: flex;
  align-items: center;
  gap: 6px;
}
.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #c0c4cc;
  display: inline-block;
}
.dot.online {
  background: #22c55e;
}
.typing {
  color: #e60012;
  margin-left: 6px;
}
.pane-messages {
  flex: 1;
  overflow-y: auto;
  padding: 18px 20px;
}
.message-row {
  display: flex;
  margin-bottom: 12px;
}
.message-row.mine {
  justify-content: flex-end;
}
.bubble {
  max-width: 68%;
  background: #fff;
  border-radius: 12px;
  padding: 9px 12px;
  box-shadow: 0 1px 4px rgba(17, 24, 39, 0.06);
}
.message-row.mine .bubble {
  background: #e60012;
  color: #fff;
}
.bubble-content {
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 13px;
  line-height: 1.6;
}
.bubble-meta {
  font-size: 10px;
  opacity: 0.65;
  margin-top: 4px;
  text-align: right;
}
.pane-input {
  background: #fff;
  border-top: 1px solid #ebeef5;
  padding: 12px;
  display: flex;
  gap: 8px;
  align-items: flex-end;
}
.empty-list,
.empty-pane {
  text-align: center;
  color: #a8abb2;
  padding: 40px 10px;
}
.empty-pane {
  margin: auto;
}
.empty-pane h3 {
  color: #606266;
  margin: 12px 0 6px;
}
.empty-pane p {
  font-size: 13px;
  line-height: 1.7;
}
.muted {
  color: #909399;
  font-weight: 400;
  font-size: 12px;
}
</style>
