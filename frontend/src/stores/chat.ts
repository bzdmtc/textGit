import { computed, reactive, ref } from 'vue'
import { defineStore } from 'pinia'
import { chatApi, type ChatContact, type ChatConversation, type ChatMessage } from '@/api/chat'
import { useAuthStore } from '@/stores/auth'

export const useChatStore = defineStore('chat', () => {
  const auth = useAuthStore()

  const contacts = ref<ChatContact[]>([])
  const conversations = ref<ChatConversation[]>([])
  const messages = reactive<Record<number, ChatMessage[]>>({})
  const online = reactive<Record<number, boolean>>({})
  const activeId = ref<number | null>(null)
  const connected = ref(false)
  const typingPeerId = ref<number | null>(null)
  const aiTyping = ref<number | null>(null)
  const aiDrafts = reactive<Record<number, string>>({})

  let socket: WebSocket | null = null
  let reconnectTimer: number | undefined
  let heartbeatTimer: number | undefined
  let typingTimer: number | undefined
  let initPromise: Promise<void> | null = null
  let initialized = false

  const activeConversation = computed(
    () => conversations.value.find((item) => item.id === activeId.value) || null,
  )
  const activeMessages = computed(() => (activeId.value ? messages[activeId.value] || [] : []))
  const activeDraft = computed(() => (activeId.value ? aiDrafts[activeId.value] || '' : ''))
  const unreadTotal = computed(() =>
    conversations.value.reduce((sum, item) => sum + (item.unread || 0), 0),
  )
  const activeTyping = computed(
    () => typingPeerId.value !== null && typingPeerId.value === activeConversation.value?.peerUserId,
  )

  function onlineOf(userId: number): boolean {
    if (typeof online[userId] === 'boolean') {
      return online[userId]
    }
    const conversation = conversations.value.find((item) => item.peerUserId === userId)
    if (conversation) {
      return conversation.peerOnline
    }
    return contacts.value.find((item) => item.userId === userId)?.online ?? false
  }

  async function init() {  // 第 1 步：加载联系人和会话，准备连接
    if (initPromise) {
      return initPromise
    }
    initPromise = (async () => {
      if (!auth.isLoggedIn) {
        return
      }
      if (!auth.me) {
        try {
          await auth.fetchMe()
        } catch {
          return
        }
      }
      await Promise.all([loadContacts(), loadConversations()])
      connect()
      initialized = true
    })()
    try {
      await initPromise
    } finally {
      initPromise = null
    }
  }

  async function loadContacts() {  // 第 1 步：加载联系人
    const [teachers, service] = await Promise.all([
      chatApi.contacts('TEACHER'),
      chatApi.contacts('SERVICE'),
    ])
    contacts.value = [...teachers.data.data, ...service.data.data]
    contacts.value.forEach((item) => {
      online[item.userId] = item.online
    })
  }

  async function loadConversations() {  // 第 1 步：加载历史会话
    const response = await chatApi.conversations()
    conversations.value = response.data.data
    conversations.value.forEach((item) => {
      online[item.peerUserId] = item.peerOnline
    })
  }

  async function loadMessages(conversationId: number, force = false) {
    if (!force && messages[conversationId]?.length) {
      return
    }
    const response = await chatApi.messages(conversationId)
    messages[conversationId] = [...response.data.data].sort((a, b) => a.seq - b.seq)
  }

  function connect() {  // 第 2/3 步：换 ticket 并建立 WebSocket
    if (!auth.isLoggedIn) {
      return
    }
    if (socket && (socket.readyState === WebSocket.OPEN || socket.readyState === WebSocket.CONNECTING)) {
      return
    }
    chatApi
      .wsTicket()
      .then((response) => {
        const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws'
        const ws = new WebSocket(
          `${protocol}://${window.location.host}/ws/chat?ticket=${encodeURIComponent(response.data.data.ticket)}`,
        )
        socket = ws
        ws.onopen = () => {
          connected.value = true
          startHeartbeat()
        }
        ws.onmessage = (event) => {
          try {
            handleEvent(JSON.parse(event.data))
          } catch {
            // ignore malformed frame
          }
        }
        ws.onclose = () => {
          connected.value = false
          stopHeartbeat()
          if (auth.isLoggedIn) {
            scheduleReconnect()
          }
        }
        ws.onerror = () => {
          ws.close()
        }
      })
      .catch(() => scheduleReconnect())
  }

  function scheduleReconnect() {  // 第 9 步：断线重连
    if (reconnectTimer || !auth.isLoggedIn) {
      return
    }
    reconnectTimer = window.setTimeout(() => {
      reconnectTimer = undefined
      connect()
    }, 3000)
  }

  function startHeartbeat() {  // 第 9 步：25 秒心跳
    stopHeartbeat()
    heartbeatTimer = window.setInterval(() => {
      if (socket?.readyState === WebSocket.OPEN) {
        socket.send(JSON.stringify({ type: 'PING', ts: Date.now() }))
      }
    }, 25000)
  }

  function stopHeartbeat() {
    if (heartbeatTimer) {
      window.clearInterval(heartbeatTimer)
      heartbeatTimer = undefined
    }
  }

  function handleEvent(data: Record<string, unknown>) {  // 第 8 步：按类型处理消息/在线/AI 事件
    const type = data.type as string
    if (type === 'MESSAGE' && data.message) {
      handleIncoming(data.message as ChatMessage)
    } else if (type === 'ACK' && data.message) {
      handleAck(data.clientMsgId as string, data.message as ChatMessage)
    } else if (type === 'PRESENCE') {
      const userId = Number(data.userId)
      const isOnline = Boolean(data.online)
      online[userId] = isOnline
      contacts.value.forEach((item) => {
        if (item.userId === userId) {
          item.online = isOnline
        }
      })
      conversations.value.forEach((item) => {
        if (item.peerUserId === userId) {
          item.peerOnline = isOnline
        }
      })
    } else if (type === 'TYPING') {
      const userId = Number(data.userId)
      if (Boolean(data.typing)) {
        typingPeerId.value = userId
        if (typingTimer) {
          window.clearTimeout(typingTimer)
        }
        typingTimer = window.setTimeout(() => {
          typingPeerId.value = null
        }, 4000)
      } else if (typingPeerId.value === userId) {
        typingPeerId.value = null
      }
    } else if (type === 'AI_TYPING') {
      const conversationId = Number(data.conversationId)
      aiTyping.value = Boolean(data.typing) ? conversationId : null
    } else if (type === 'AI_DELTA') {
      const conversationId = Number(data.conversationId)
      aiDrafts[conversationId] = (aiDrafts[conversationId] || '') + String(data.delta || '')
    } else if (type === 'CONVERSATION_CLOSED') {
      const conversation = conversations.value.find((item) => item.id === Number(data.conversationId))
      if (conversation) {
        conversation.status = 'CLOSED'
      }
    }
  }

  function handleIncoming(message: ChatMessage) {  // 第 8 步：收到 MESSAGE，按 seq 排序
    if (message.senderId === auth.me?.user.id) {
      return
    }
    const list = (messages[message.conversationId] ||= [])
    if (list.some((item) => item.id === message.id)) {
      return
    }
    list.push(message)
    list.sort((a, b) => a.seq - b.seq)
    delete aiDrafts[message.conversationId]
    if (aiTyping.value === message.conversationId) {
      aiTyping.value = null
    }

    const conversation = conversations.value.find((item) => item.id === message.conversationId)
    if (conversation) {
      conversation.lastMessage = message.content
      conversation.lastMessageAt = message.createdAt
      if (activeId.value === message.conversationId) {
        void markRead(message.conversationId)
      } else {
        conversation.unread = (conversation.unread || 0) + 1
      }
    } else {
      void loadConversations()
    }
  }

  function handleAck(clientMsgId: string, message: ChatMessage) {  // 第 7 步：收到 ACK，替换发送中消息
    const list = messages[message.conversationId] || []
    const index = list.findIndex((item) => item.clientMsgId === clientMsgId)
    if (index >= 0) {
      list[index] = { ...message, clientMsgId }
    } else if (!list.some((item) => item.id === message.id)) {
      list.push(message)
      list.sort((a, b) => a.seq - b.seq)
    }
    const conversation = conversations.value.find((item) => item.id === message.conversationId)
    if (conversation) {
      conversation.lastMessage = message.content
      conversation.lastMessageAt = message.createdAt
    }
  }

  async function openConversation(conversation: ChatConversation) {
    activeId.value = conversation.id
    await loadMessages(conversation.id)
    await markRead(conversation.id)
    typingPeerId.value = null
  }

  async function markRead(conversationId: number) {
    const conversation = conversations.value.find((item) => item.id === conversationId)
    if (conversation) {
      conversation.unread = 0
    }
    try {
      await chatApi.markRead(conversationId)
    } catch {
      // next open will retry
    }
  }

  async function createConversation(kind: 'TEACHER' | 'SERVICE', teacherId?: number) {
    const response = await chatApi.createConversation(kind, teacherId)
    const conversation = response.data.data
    const index = conversations.value.findIndex((item) => item.id === conversation.id)
    if (index >= 0) {
      conversations.value[index] = conversation
    } else {
      conversations.value.unshift(conversation)
    }
    online[conversation.peerUserId] = conversation.peerOnline
    return conversation
  }

  async function send(content: string) {  // 第 5 步：乐观显示，WS 发送，断线走 REST
    const conversation = activeConversation.value
    const text = content.trim()
    if (!conversation || !text) {
      return
    }
    const clientMsgId =
      typeof crypto !== 'undefined' && 'randomUUID' in crypto
        ? crypto.randomUUID()
        : `${Date.now()}-${Math.random().toString(16).slice(2)}`
    const optimistic: ChatMessage = {  // 第 5 步：先插入“发送中”的乐观消息
      id: 0,
      conversationId: conversation.id,
      senderId: auth.me?.user.id || 0,
      senderName: auth.displayName,
      content: text,
      contentType: 'TEXT',
      seq: 0,
      createdAt: new Date().toISOString(),
      clientMsgId,
    }
    const list = (messages[conversation.id] ||= [])
    list.push(optimistic)
    conversation.lastMessage = text
    conversation.lastMessageAt = optimistic.createdAt

    if (socket?.readyState === WebSocket.OPEN) {  // 第 5 步：WebSocket 发送 SEND
      socket.send(
        JSON.stringify({
          type: 'SEND',
          conversationId: conversation.id,
          clientMsgId,
          content: text,
          contentType: 'TEXT',
        }),
      )
      return
    }

    // 第 5 步：WebSocket 暂时断开时退回 REST，保证消息不丢
    try {
      const response = await chatApi.send({
        conversationId: conversation.id,
        clientMsgId,
        content: text,
        contentType: 'TEXT',
      })
      handleAck(clientMsgId, response.data.data)
    } catch {
      const index = list.findIndex((item) => item.clientMsgId === clientMsgId)
      if (index >= 0) {
        list.splice(index, 1)
      }
    }
  }

  function sendTyping(typing: boolean) {  // 第 8 步：发送“正在输入”状态
    if (socket?.readyState === WebSocket.OPEN && activeId.value) {
      socket.send(
        JSON.stringify({
          type: 'TYPING',
          conversationId: activeId.value,
          typing,
        }),
      )
    }
  }

  async function closeConversation(conversationId: number) {
    await chatApi.close(conversationId)
    const conversation = conversations.value.find((item) => item.id === conversationId)
    if (conversation) {
      conversation.status = 'CLOSED'
    }
  }

  function closeActive() {
    activeId.value = null
  }

  function reset() {
    if (socket) {
      socket.onclose = null
      socket.close()
      socket = null
    }
    if (reconnectTimer) {
      window.clearTimeout(reconnectTimer)
      reconnectTimer = undefined
    }
    stopHeartbeat()
    if (typingTimer) {
      window.clearTimeout(typingTimer)
      typingTimer = undefined
    }
    contacts.value = []
    conversations.value = []
    Object.keys(messages).forEach((key) => delete messages[Number(key)])
    Object.keys(online).forEach((key) => delete online[Number(key)])
    Object.keys(aiDrafts).forEach((key) => delete aiDrafts[Number(key)])
    activeId.value = null
    connected.value = false
    typingPeerId.value = null
    aiTyping.value = null
    initialized = false
    initPromise = null
  }

  function isInitialized() {
    return initialized
  }

  return {
    contacts,
    conversations,
    messages,
    activeId,
    connected,
    activeConversation,
    activeMessages,
    activeDraft,
    activeTyping,
    aiTyping,
    unreadTotal,
    onlineOf,
    init,
    loadContacts,
    loadConversations,
    loadMessages,
    openConversation,
    markRead,
    createConversation,
    send,
    sendTyping,
    closeConversation,
    closeActive,
    reset,
    isInitialized,
  }
})
