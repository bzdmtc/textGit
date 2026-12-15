<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { ArrowLeft, ChatDotRound, Close, Promotion } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useChatStore } from '@/stores/chat'
import type { ChatContact } from '@/api/chat'
import { parseUtc } from '@/utils/format'

const auth = useAuthStore()
const chat = useChatStore()

const open = ref(false)
const input = ref('')
const listRef = ref<HTMLElement | null>(null)

const visible = computed(
  () =>
    auth.isLoggedIn &&
    auth.hasPriv('chat', 'use') &&
    !auth.hasPriv('chat', 'service'),
)
const teachers = computed(() => chat.contacts.filter((item) => item.kind === 'TEACHER'))
const serviceContacts = computed(() => chat.contacts.filter((item) => item.kind === 'SERVICE'))
const recent = computed(() => chat.conversations.filter((item) => item.status === 'OPEN'))
const active = computed(() => chat.activeConversation)
const peerOnline = computed(() => (active.value ? chat.onlineOf(active.value.peerUserId) : false))

onMounted(() => {
  if (visible.value) {
    void chat.init()
  }
})

watch(open, (value) => {
  if (value) {
    void chat.init()
    void scrollToBottom()
  }
})

watch(
  () => chat.activeMessages.length,
  () => void scrollToBottom(),
)

watch(
  () => chat.activeDraft.length,
  () => void scrollToBottom(),
)

function quickAsk(question: string) {  // 快捷提问
  input.value = question
  void send()
}

async function scrollToBottom() {
  await nextTick()
  if (listRef.value) {
    listRef.value.scrollTop = listRef.value.scrollHeight
  }
}

function toggle() {
  open.value = !open.value
}

async function start(contact: ChatContact) {
  const conversation = await chat.createConversation(
    contact.kind,
    contact.teacherId ?? undefined,
  )
  await chat.openConversation(conversation)
  await scrollToBottom()
}

async function openConversation(id: number) {
  const conversation = chat.conversations.find((item) => item.id === id)
  if (conversation) {
    await chat.openConversation(conversation)
    await scrollToBottom()
  }
}

async function send() {  // 第 5 步：学生点击发送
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

function formatTime(value?: string | null) {
  const date = parseUtc(value)
  if (!date) {
    return ''
  }
  const now = new Date()
  const sameDay = date.toDateString() === now.toDateString()
  return sameDay
    ? date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
    : `${date.getMonth() + 1}-${date.getDate()} ${date.toLocaleTimeString('zh-CN', {
        hour: '2-digit',
        minute: '2-digit',
      })}`
}
</script>

<template>
  <div v-if="visible" class="chat-widget">
    <div v-if="open" class="chat-panel">
      <div class="chat-panel-header">
        <div>
          <div class="chat-title">在线咨询</div>
          <div class="chat-sub">
            <span class="dot" :class="{ online: chat.connected }"></span>
            {{ chat.connected ? '实时连接中' : '连接中…' }}
          </div>
        </div>
        <el-button text circle @click="open = false">
          <el-icon><Close /></el-icon>
        </el-button>
      </div>

      <template v-if="!active">
        <div class="chat-body">
          <div v-if="recent.length" class="chat-section">
            <div class="section-title">最近会话</div>
            <button
              v-for="item in recent"
              :key="item.id"
              class="contact-row"
              @click="openConversation(item.id)"
            >
              <el-avatar :size="38" :src="item.peerAvatar || undefined">
                {{ item.peerName.slice(0, 1) }}
              </el-avatar>
              <div class="contact-main">
                <div class="contact-name">
                  {{ item.peerName }}
                  <span class="dot" :class="{ online: chat.onlineOf(item.peerUserId) }"></span>
                </div>
                <div class="contact-desc">{{ item.lastMessage || '开始咨询' }}</div>
              </div>
              <span v-if="item.unread" class="unread">{{ item.unread }}</span>
            </button>
          </div>

          <div class="chat-section">
            <div class="section-title">授课老师</div>
            <button
              v-for="contact in teachers"
              :key="`t-${contact.userId}`"
              class="contact-row"
              @click="start(contact)"
            >
              <el-avatar :size="38" :src="contact.avatar || undefined">
                {{ contact.name.slice(0, 1) }}
              </el-avatar>
              <div class="contact-main">
                <div class="contact-name">
                  {{ contact.name }}
                  <span class="dot" :class="{ online: contact.online }"></span>
                </div>
                <div class="contact-desc">
                  {{ contact.title || '授课老师' }} · {{ contact.online ? '在线' : '离线' }}
                </div>
              </div>
            </button>
          </div>

          <div class="chat-section">
            <div class="section-title">智能客服</div>
            <button
              v-for="contact in serviceContacts"
              :key="`s-${contact.userId}`"
              class="contact-row"
              @click="start(contact)"
            >
              <el-avatar :size="38" style="background: #e60012">
                {{ contact.name.slice(0, 1) }}
              </el-avatar>
              <div class="contact-main">
                <div class="contact-name">
                  {{ contact.name }}
                  <span class="dot" :class="{ online: contact.online }"></span>
                </div>
                <div class="contact-desc">
                  {{ contact.title || '课程咨询' }} · {{ contact.online ? '在线' : '离线' }}
                </div>
              </div>
            </button>
          </div>
        </div>
      </template>

      <template v-else>
        <div class="chat-conversation-header">
          <el-button text circle @click="chat.closeActive()">
            <el-icon><ArrowLeft /></el-icon>
          </el-button>
          <div class="conversation-title">
            <div class="contact-name">
              {{ active.peerName }}
              <span class="dot" :class="{ online: peerOnline }"></span>
            </div>
            <div class="contact-desc">
              {{ active.peerTitle || (active.kind === 'SERVICE' ? '智能客服' : '授课老师') }}
              · {{ peerOnline ? '在线' : '离线' }}
              <span v-if="chat.activeTyping" class="typing">正在输入…</span>
              <span v-if="chat.aiTyping === active.id" class="typing">智能客服正在生成…</span>
            </div>
          </div>
        </div>

        <div ref="listRef" class="chat-messages">
          <div
            v-for="message in chat.activeMessages"
            :key="message.clientMsgId || message.id"
            class="message-row"
            :class="{ mine: message.senderId === auth.me?.user.id }"
          >
            <div class="bubble">
              <div class="bubble-content">{{ message.content }}</div>
              <div class="bubble-meta">
                {{ formatTime(message.createdAt) }}
                <span v-if="message.senderId === auth.me?.user.id && message.id === 0">发送中</span>
              </div>
            </div>
          </div>
          <div v-if="!chat.activeMessages.length && !chat.activeDraft" class="empty-chat">
            {{ active.kind === 'SERVICE'
              ? '智能客服在线，可以直接问课程、价格、报名、资料等问题'
              : peerOnline ? '对方在线，发条消息开始咨询吧' : '对方当前离线，消息会先保存，上线后可查看' }}
          </div>
          <div v-if="chat.activeDraft" class="message-row">
            <div class="bubble streaming">
              <div class="bubble-content">{{ chat.activeDraft }}</div>
              <div class="bubble-meta">智能客服正在输入…</div>
            </div>
          </div>
        </div>

        <div v-if="active.kind === 'SERVICE'" class="quick-ask">
          <button @click="quickAsk('你们有哪些课程？价格是多少？')">课程价格</button>
          <button @click="quickAsk('怎么报名？支付方式有哪些？')">如何报名</button>
          <button @click="quickAsk('退款规则是什么？')">退款规则</button>
          <button @click="quickAsk('资料在哪里下载？')">资料下载</button>
        </div>
        <div v-if="active.kind === 'SERVICE'" class="ai-note">AI 回答仅供参考，具体以页面为准</div>

        <div class="chat-input">
          <el-input
            v-model="input"
            type="textarea"
            :rows="2"
            resize="none"
            maxlength="2000"
            placeholder="输入消息，Enter 发送，Shift+Enter 换行"
            @keydown="onEnter"
          />
          <el-button type="primary" :icon="Promotion" @click="send">发送</el-button>
        </div>
      </template>
    </div>

    <el-badge :value="chat.unreadTotal" :hidden="chat.unreadTotal === 0" class="chat-fab-badge">
      <button class="chat-fab" @click="toggle">
        <el-icon :size="24"><ChatDotRound /></el-icon>
      </button>
    </el-badge>
  </div>
</template>

<style scoped>
.chat-widget {
  position: fixed;
  right: 28px;
  bottom: 28px;
  z-index: 2000;
}
.chat-fab {
  width: 56px;
  height: 56px;
  border: none;
  border-radius: 50%;
  background: linear-gradient(135deg, #e60012, #ff7a00);
  color: #fff;
  cursor: pointer;
  box-shadow: 0 10px 24px rgba(230, 0, 18, 0.3);
  display: flex;
  align-items: center;
  justify-content: center;
}
.chat-panel {
  position: absolute;
  right: 0;
  bottom: 72px;
  width: 380px;
  height: 560px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 18px 50px rgba(17, 24, 39, 0.18);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.chat-panel-header {
  padding: 16px 18px;
  background: linear-gradient(135deg, #e60012, #ff7a00);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.chat-title {
  font-size: 16px;
  font-weight: 700;
}
.chat-sub {
  font-size: 12px;
  opacity: 0.9;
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
  flex-shrink: 0;
}
.dot.online {
  background: #22c55e;
}
.chat-body {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}
.chat-section + .chat-section {
  margin-top: 16px;
}
.section-title {
  font-size: 12px;
  color: #909399;
  margin: 4px 6px 8px;
}
.contact-row {
  width: 100%;
  border: none;
  background: transparent;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 8px;
  border-radius: 10px;
  cursor: pointer;
  text-align: left;
}
.contact-row:hover {
  background: #f5f7fa;
}
.contact-main {
  flex: 1;
  min-width: 0;
}
.contact-name {
  font-size: 14px;
  color: #111827;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 6px;
}
.contact-desc {
  font-size: 12px;
  color: #909399;
  margin-top: 3px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.unread {
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  border-radius: 10px;
  background: #e60012;
  color: #fff;
  font-size: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.chat-conversation-header {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 10px 12px;
  border-bottom: 1px solid #f0f2f5;
}
.conversation-title {
  flex: 1;
  min-width: 0;
}
.typing {
  color: #e60012;
  margin-left: 6px;
}
.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 14px;
  background: #f7f8fa;
}
.message-row {
  display: flex;
  margin-bottom: 10px;
}
.message-row.mine {
  justify-content: flex-end;
}
.bubble {
  max-width: 78%;
  background: #fff;
  border-radius: 12px;
  padding: 8px 11px;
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
  margin-top: 3px;
  text-align: right;
}
.empty-chat {
  text-align: center;
  color: #a8abb2;
  font-size: 12px;
  margin-top: 40px;
  line-height: 1.8;
}
.bubble.streaming {
  background: #fff7f7;
  border: 1px dashed #f3b4b4;
}
.quick-ask {
  display: flex;
  gap: 6px;
  padding: 8px 10px 0;
  flex-wrap: wrap;
}
.quick-ask button {
  border: 1px solid #f0d0d0;
  background: #fff7f7;
  color: #b42318;
  border-radius: 999px;
  padding: 3px 9px;
  font-size: 11px;
  cursor: pointer;
}
.quick-ask button:hover {
  border-color: #e60012;
}
.ai-note {
  padding: 4px 12px 0;
  font-size: 10px;
  color: #a8abb2;
  text-align: center;
}
.chat-input {
  border-top: 1px solid #f0f2f5;
  padding: 10px;
  display: flex;
  gap: 8px;
  align-items: flex-end;
}
</style>
