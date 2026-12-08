import http from './http'
import type { ApiResponse } from '@/types'

export interface ChatContact {
  userId: number
  teacherId?: number | null
  name: string
  title?: string | null
  avatar?: string | null
  kind: 'TEACHER' | 'SERVICE'
  online: boolean
}

export interface ChatConversation {
  id: number
  kind: 'TEACHER' | 'SERVICE'
  studentId: number
  studentName: string
  peerUserId: number
  teacherId?: number | null
  peerName: string
  peerAvatar?: string | null
  peerTitle?: string | null
  peerOnline: boolean
  lastMessage?: string | null
  lastMessageAt?: string | null
  unread: number
  status: 'OPEN' | 'CLOSED'
}

export interface ChatMessage {
  id: number
  conversationId: number
  senderId: number
  senderName: string
  content: string
  contentType: string
  seq: number
  createdAt: string
  clientMsgId?: string
}

export interface WsTicket {
  ticket: string
  expiresIn: number
}

export interface AiSettings {
  provider: string
  baseUrl: string
  model: string
  keyMask: string
  hasKey: boolean
  temperature: number
  maxTokens: number
  enabled: boolean
  source: string
}

export interface AiSettingsPayload {
  provider: string
  baseUrl: string
  model: string
  apiKey?: string
  temperature: number
  maxTokens: number
  enabled: boolean
}

export interface AiTestResult {
  ok: boolean
  message: string
  latencyMs: number
  reply: string
}

export const chatApi = {
  contacts(kind: 'TEACHER' | 'SERVICE') {
    return http.get<ApiResponse<ChatContact[]>>('/chat/contacts', { params: { kind } })
  },
  conversations() {
    return http.get<ApiResponse<ChatConversation[]>>('/chat/conversations')
  },
  adminConversations(status?: string) {
    return http.get<ApiResponse<ChatConversation[]>>('/admin/chat/conversations', {
      params: status ? { status } : {},
    })
  },
  createConversation(kind: 'TEACHER' | 'SERVICE', teacherId?: number) {
    return http.post<ApiResponse<ChatConversation>>('/chat/conversations', { kind, teacherId })
  },
  messages(conversationId: number, beforeSeq?: number, limit = 30) {
    return http.get<ApiResponse<ChatMessage[]>>(`/chat/conversations/${conversationId}/messages`, {
      params: { beforeSeq, limit },
    })
  },
  markRead(conversationId: number) {
    return http.post<ApiResponse<void>>(`/chat/conversations/${conversationId}/read`)
  },
  send(payload: {  // 第 5 步：REST 兜底发送
    conversationId: number
    clientMsgId: string
    content: string
    contentType?: string
  }) {
    return http.post<ApiResponse<ChatMessage>>('/chat/messages', payload)
  },
  unread() {
    return http.get<ApiResponse<number>>('/chat/unread-count')
  },
  wsTicket() {  // 第 2 步：换一次性 WebSocket ticket
    return http.post<ApiResponse<WsTicket>>('/chat/ws-ticket')
  },
  close(conversationId: number) {
    return http.post<ApiResponse<void>>(`/admin/chat/conversations/${conversationId}/close`)
  },
  aiSettings() {
    return http.get<ApiResponse<AiSettings>>('/admin/chat/ai-settings')
  },
  saveAiSettings(payload: AiSettingsPayload) {
    return http.put<ApiResponse<AiSettings>>('/admin/chat/ai-settings', payload)
  },
  testAiSettings(payload: AiSettingsPayload) {
    return http.post<ApiResponse<AiTestResult>>('/admin/chat/ai-settings/test', payload)
  },
}
