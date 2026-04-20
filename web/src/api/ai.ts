import http from './http'
import type { ApiEnvelope } from './admin'

export interface AiChatRequest {
  sessionId?: number
  message: string
}

export interface AiChatMessage {
  id: number
  role: 'user' | 'assistant'
  content: string
}

export interface AiChatSession {
  id: number
  title: string
  updatedAt: string
}

export interface AiChatResponse {
  sessionId: number
  reply: string
  messages: AiChatMessage[]
}

export const chatWithAi = (data: AiChatRequest) =>
  http.post<ApiEnvelope<AiChatResponse>>('/api/ai/chat', data)

export const listAiSessions = () =>
  http.get<ApiEnvelope<AiChatSession[]>>('/api/ai/sessions')

export const getAiSessionMessages = (id: number) =>
  http.get<ApiEnvelope<AiChatMessage[]>>(`/api/ai/sessions/${id}/messages`)

export const deleteAiSession = (id: number) =>
  http.delete<ApiEnvelope<null>>(`/api/ai/sessions/${id}`)
