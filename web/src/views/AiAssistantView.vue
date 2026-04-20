<template>
  <section class="ai-page">
    <aside class="chat-list glass-panel">
      <div class="chat-list-header">
        <h3>历史对话</h3>
        <button class="btn btn-primary" @click="newChat">新建对话</button>
      </div>
      <ul>
        <li v-for="session in sessions" :key="session.id" :class="{ active: session.id === activeSessionId }">
          <button class="session-title" @click="switchSession(session.id)">{{ session.title }}</button>
          <button class="session-del" @click="confirmDeleteSession(session)">删除</button>
        </li>
      </ul>
      <p v-if="sessions.length === 0" class="empty-tip">暂无历史对话</p>
    </aside>

    <main class="chat-main glass-panel">
      <header class="chat-header">
        <div>
          <h2>DeepSeek 智能助手</h2>
          <p>可用于管理建议、配置生成、问题排查等日常操作。</p>
        </div>
        <div class="chat-header-actions">
          <button class="btn btn-secondary" @click="triggerAvatarUpload">更换头像</button>
          <span class="status-dot">在线</span>
        </div>
      </header>

      <div class="chat-window">
        <div
          v-for="m in activeMessages"
          :key="m.id"
          :class="['msg-item', m.role === 'user' ? 'user' : 'assistant']"
        >
          <div v-if="m.role !== 'user'" class="avatar ai-avatar" aria-label="DeepSeek 头像">
            <svg viewBox="0 0 48 48" role="img" aria-hidden="true">
              <defs>
                <linearGradient id="dsRing" x1="0" x2="1" y1="0" y2="1">
                  <stop offset="0%" stop-color="#22d3ee" />
                  <stop offset="100%" stop-color="#3b82f6" />
                </linearGradient>
              </defs>
              <circle cx="24" cy="24" r="19" fill="none" stroke="url(#dsRing)" stroke-width="3" />
              <path
                d="M15 17.5h11.8c5.4 0 8.7 2.9 8.7 7.5s-3.3 7.5-8.7 7.5H15zm4.1 3.8v7.4h7.2c3 0 4.8-1.3 4.8-3.7s-1.8-3.7-4.8-3.7z"
                fill="#dbeafe"
              />
            </svg>
          </div>

          <div class="bubble-wrap">
            <div class="bubble">{{ m.content }}</div>
            <div class="msg-actions">
              <button class="copy-btn" @click="copyMessage(m.content)">复制</button>
              <button
                v-if="m.role === 'user' && m.localStatus === 'failed'"
                class="retry-btn"
                :disabled="sending"
                @click="retrySendMessage(m)"
              >
                重试发送
              </button>
              <span v-if="m.role === 'user' && m.localStatus === 'sending'" class="msg-status">发送中...</span>
              <span v-if="m.role === 'user' && m.localStatus === 'failed'" class="msg-status error">发送失败</span>
            </div>
          </div>

          <div v-if="m.role === 'user'" class="avatar user-avatar" aria-label="用户头像">
            <img v-if="userAvatar" :src="userAvatar" alt="用户头像" class="user-avatar-img" />
            <span v-else>{{ userInitial }}</span>
          </div>
        </div>

        <div v-if="assistantTyping" class="msg-item assistant">
          <div class="avatar ai-avatar" aria-label="DeepSeek 头像">
            <svg viewBox="0 0 48 48" role="img" aria-hidden="true">
              <defs>
                <linearGradient id="dsRingTyping" x1="0" x2="1" y1="0" y2="1">
                  <stop offset="0%" stop-color="#22d3ee" />
                  <stop offset="100%" stop-color="#3b82f6" />
                </linearGradient>
              </defs>
              <circle cx="24" cy="24" r="19" fill="none" stroke="url(#dsRingTyping)" stroke-width="3" />
              <path
                d="M15 17.5h11.8c5.4 0 8.7 2.9 8.7 7.5s-3.3 7.5-8.7 7.5H15zm4.1 3.8v7.4h7.2c3 0 4.8-1.3 4.8-3.7s-1.8-3.7-4.8-3.7z"
                fill="#dbeafe"
              />
            </svg>
          </div>
          <div class="bubble typing-bubble" aria-label="AI 打字中">
            <span></span><span></span><span></span>
          </div>
        </div>

        <p v-if="activeMessages.length === 0 && !assistantTyping" class="empty-tip">开始提问吧，我会结合你的管理场景给出建议。</p>
      </div>

      <form class="chat-input" @submit.prevent="sendMessage">
        <textarea
          v-model.trim="inputText"
          placeholder="请输入问题，Enter 发送，Shift+Enter 换行"
          @keydown.enter.exact.prevent="sendMessage"
        />
        <button class="btn btn-primary" :disabled="!inputText || sending">{{ sending ? '发送中...' : '发送' }}</button>
      </form>

      <input
        ref="avatarInputRef"
        type="file"
        accept="image/png,image/jpeg,image/webp,image/gif"
        class="avatar-file-input"
        @change="onAvatarFileChange"
      />
    </main>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  chatWithAi,
  deleteAiSession,
  getAiSessionMessages,
  listAiSessions,
  type AiChatMessage,
  type AiChatSession
} from '../api/ai'

type MessageLocalStatus = 'sending' | 'failed' | 'sent'
type LocalChatMessage = AiChatMessage & { localStatus?: MessageLocalStatus }
type SessionWithMessages = AiChatSession & { messages: LocalChatMessage[] }

const AVATAR_STORAGE_KEY = 'ai_user_avatar_data_url'
const AVATAR_MAX_SIZE = 1.5 * 1024 * 1024

const sessions = ref<SessionWithMessages[]>([])
const activeSessionId = ref<number | null>(null)
const inputText = ref('')
const sending = ref(false)
const assistantTyping = ref(false)
const userAvatar = ref(localStorage.getItem(AVATAR_STORAGE_KEY) || '')
const avatarInputRef = ref<HTMLInputElement | null>(null)
const pendingMessageId = ref<number | null>(null)

let tempMsgId = -1
let tempSessionId = -1

const activeSession = computed(() => sessions.value.find((s) => s.id === activeSessionId.value) || null)
const activeMessages = computed(() => activeSession.value?.messages || [])

const userInitial = computed(() => {
  const raw = localStorage.getItem('nickname') || localStorage.getItem('username') || '我'
  const text = raw.trim()
  return text ? text.slice(0, 1).toUpperCase() : '我'
})

const notifyError = (text: string) => {
  window.alert(text)
}

const loadSessions = async () => {
  const res = await listAiSessions()
  const list = res.data.data || []
  sessions.value = list.map((s) => ({ ...s, messages: [] }))
  if (!activeSessionId.value && sessions.value.length > 0) {
    await switchSession(sessions.value[0].id)
  }
}

const switchSession = async (sessionId: number) => {
  activeSessionId.value = sessionId
  const target = sessions.value.find((s) => s.id === sessionId)
  if (!target) return
  if (target.messages.length > 0) return
  if (sessionId < 0) return
  try {
    const res = await getAiSessionMessages(sessionId)
    target.messages = res.data.data || []
  } catch (e: any) {
    notifyError(e?.response?.data?.message || '加载历史消息失败')
  }
}

const newChat = () => {
  activeSessionId.value = null
  inputText.value = ''
}

const copyMessage = async (content: string) => {
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(content)
      return
    }

    const textarea = document.createElement('textarea')
    textarea.value = content
    textarea.style.position = 'fixed'
    textarea.style.opacity = '0'
    textarea.style.left = '-9999px'
    document.body.appendChild(textarea)
    textarea.focus()
    textarea.select()
    textarea.setSelectionRange(0, textarea.value.length)

    const ok = document.execCommand('copy')
    document.body.removeChild(textarea)

    if (!ok) {
      notifyError('复制失败，请手动复制')
    }
  } catch {
    notifyError('复制失败，请手动复制')
  }
}

const triggerAvatarUpload = () => {
  avatarInputRef.value?.click()
}

const onAvatarFileChange = async (event: Event) => {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return

  if (!file.type.startsWith('image/')) {
    notifyError('请上传图片文件')
    input.value = ''
    return
  }

  if (file.size > AVATAR_MAX_SIZE) {
    notifyError('图片大小不能超过 1.5MB')
    input.value = ''
    return
  }

  try {
    const dataUrl = await new Promise<string>((resolve, reject) => {
      const reader = new FileReader()
      reader.onload = () => resolve(String(reader.result || ''))
      reader.onerror = () => reject(new Error('读取头像失败'))
      reader.readAsDataURL(file)
    })

    userAvatar.value = dataUrl
    localStorage.setItem(AVATAR_STORAGE_KEY, dataUrl)
  } catch {
    notifyError('头像保存失败')
  } finally {
    input.value = ''
  }
}

const ensureLocalSessionForSending = (content: string) => {
  if (activeSessionId.value) {
    const current = sessions.value.find((s) => s.id === activeSessionId.value)
    if (current) {
      return current
    }
  }

  const draft: SessionWithMessages = {
    id: tempSessionId--,
    title: content.length <= 20 ? content : content.slice(0, 20),
    updatedAt: new Date().toISOString(),
    messages: []
  }
  sessions.value.unshift(draft)
  activeSessionId.value = draft.id
  return draft
}

const sendMessageToAi = async (content: string, messageId?: number) => {
  if (sending.value) return

  const localSession = ensureLocalSessionForSending(content)
  sessions.value = [localSession, ...sessions.value.filter((s) => s.id !== localSession.id)]

  let localMessageId = messageId
  if (typeof localMessageId !== 'number') {
    localMessageId = tempMsgId--
    localSession.messages.push({
      id: localMessageId,
      role: 'user',
      content,
      localStatus: 'sending'
    })
  } else {
    const msg = localSession.messages.find((m) => m.id === localMessageId)
    if (msg) {
      msg.localStatus = 'sending'
    }
  }

  pendingMessageId.value = localMessageId
  sending.value = true
  assistantTyping.value = true

  try {
    const res = await chatWithAi({
      sessionId: localSession.id > 0 ? localSession.id : undefined,
      message: content
    })

    const data = res.data.data
    let session = sessions.value.find((s) => s.id === data.sessionId)
    if (!session) {
      session = {
        id: data.sessionId,
        title: localSession.title,
        updatedAt: new Date().toISOString(),
        messages: []
      }
      sessions.value.unshift(session)
    }

    session.messages = (data.messages || []).map((m: AiChatMessage) => ({ ...m, localStatus: 'sent' }))
    activeSessionId.value = session.id

    sessions.value = [
      session,
      ...sessions.value.filter((s) => s.id !== session!.id && s.id !== localSession.id)
    ]
  } catch (e: any) {
    const failedSession = sessions.value.find((s) => s.id === localSession.id)
    const failedMsg = failedSession?.messages.find((m) => m.id === localMessageId)
    if (failedMsg) {
      failedMsg.localStatus = 'failed'
    }
    notifyError(e?.response?.data?.message || e?.message || 'AI 调用失败')
  } finally {
    pendingMessageId.value = null
    assistantTyping.value = false
    sending.value = false
  }
}

const sendMessage = async () => {
  if (!inputText.value || sending.value) return
  const content = inputText.value.replace(/\n{3,}/g, '\n\n')
  inputText.value = ''
  await sendMessageToAi(content)
}

const retrySendMessage = async (msg: LocalChatMessage) => {
  if (msg.role !== 'user') return
  await sendMessageToAi(msg.content, msg.id)
}

const confirmDeleteSession = async (session: SessionWithMessages) => {
  if (!window.confirm(`确认删除对话「${session.title}」吗？删除后不可恢复。`)) {
    return
  }

  try {
    if (session.id > 0) {
      await deleteAiSession(session.id)
    }
    sessions.value = sessions.value.filter((s) => s.id !== session.id)
    if (activeSessionId.value === session.id) {
      activeSessionId.value = sessions.value[0]?.id ?? null
      if (activeSessionId.value) {
        await switchSession(activeSessionId.value)
      }
    }
  } catch (e: any) {
    notifyError(e?.response?.data?.message || '删除对话失败')
  }
}

onMounted(async () => {
  try {
    await loadSessions()
  } catch (e: any) {
    notifyError(e?.response?.data?.message || '加载对话列表失败')
  }
})
</script>

<style scoped>
.ai-page {
  --bg: linear-gradient(140deg, #0b1022 0%, #111a36 48%, #122a30 100%);
  --panel: rgba(17, 24, 39, 0.72);
  --panel-border: rgba(96, 165, 250, 0.24);
  --text-main: #e2e8f0;
  --text-sub: #9fb0ca;
  --ai-bubble: linear-gradient(140deg, #16223f, #1e3a5f);
  --user-bubble: linear-gradient(140deg, #1d4ed8, #3b82f6);
  display: grid;
  grid-template-columns: 300px 1fr;
  gap: 12px;
  min-height: calc(100vh - 92px);
  padding: 10px;
  background: var(--bg);
  border-radius: 12px;
}

.glass-panel {
  background: var(--panel);
  border: 1px solid var(--panel-border);
  border-radius: 10px;
  backdrop-filter: blur(8px);
  box-shadow: inset 0 0 16px rgba(59, 130, 246, 0.08), 0 10px 24px rgba(2, 6, 23, 0.35);
}

.chat-list { padding: 10px; }
.chat-list-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.chat-list-header h3 { color: var(--text-main); margin: 0; }
.chat-list ul { margin: 0; padding: 0; list-style: none; display: grid; gap: 6px; }
.chat-list li { padding: 8px; border-radius: 6px; background: rgba(30, 41, 59, 0.8); display: grid; grid-template-columns: 1fr auto; gap: 6px; align-items: center; border: 1px solid rgba(71, 85, 105, 0.5); }
.chat-list li.active { background: rgba(30, 64, 175, 0.35); border-color: rgba(96, 165, 250, 0.8); }
.session-title { border: none; background: transparent; text-align: left; cursor: pointer; color: var(--text-main); }
.session-del { border: none; background: #ef4444; color: #fff; border-radius: 4px; height: 24px; padding: 0 8px; cursor: pointer; }

.chat-main { display: grid; grid-template-rows: auto 1fr auto; min-height: 0; }
.chat-header { padding: 12px 14px; border-bottom: 1px solid rgba(96, 165, 250, 0.22); display: flex; align-items: center; justify-content: space-between; }
.chat-header h2 { margin: 0; font-size: 20px; color: var(--text-main); }
.chat-header p { margin: 6px 0 0; color: var(--text-sub); font-size: 13px; }
.chat-header-actions { display: flex; align-items: center; gap: 10px; }
.status-dot { display: inline-flex; align-items: center; gap: 6px; color: #93c5fd; font-size: 12px; }
.status-dot::before { content: ''; width: 8px; height: 8px; border-radius: 50%; background: #22c55e; box-shadow: 0 0 10px #22c55e; }

.chat-window { padding: 14px; overflow: auto; display: grid; gap: 12px; background: radial-gradient(circle at top right, rgba(59,130,246,.12), transparent 40%), rgba(15, 23, 42, 0.55); }
.msg-item { display: flex; align-items: flex-start; gap: 10px; }
.msg-item.user { justify-content: flex-end; }
.msg-item.assistant { justify-content: flex-start; }

.avatar {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 12px;
  flex-shrink: 0;
  border: 1px solid rgba(148, 163, 184, 0.35);
  overflow: hidden;
  margin-top: 2px;
}

.ai-avatar {
  background: linear-gradient(145deg, #0f172a, #1d4ed8);
  color: #dbeafe;
  box-shadow: 0 0 14px rgba(59, 130, 246, 0.45);
}

.ai-avatar svg {
  width: 24px;
  height: 24px;
}

.user-avatar {
  background: linear-gradient(145deg, #1e293b, #334155);
  color: #f8fafc;
}

.user-avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.bubble-wrap {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.msg-item.user .bubble-wrap {
  align-items: flex-end;
}

.bubble {
  width: fit-content;
  max-width: min(72%, 760px);
  padding: 10px 12px;
  border-radius: 12px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
  color: #f8fafc;
  border: 1px solid rgba(148, 163, 184, 0.25);
}

.msg-item.assistant .bubble {
  background: var(--ai-bubble);
}

.msg-item.user .bubble {
  background: var(--user-bubble);
  border-color: rgba(191, 219, 254, 0.55);
}

.msg-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.copy-btn,
.retry-btn {
  border: 1px solid rgba(148, 163, 184, 0.35);
  background: rgba(15, 23, 42, 0.5);
  color: #cbd5e1;
  border-radius: 6px;
  padding: 2px 8px;
  font-size: 12px;
  cursor: pointer;
}

.copy-btn:hover,
.retry-btn:hover {
  background: rgba(30, 41, 59, 0.9);
  color: #fff;
}

.retry-btn {
  border-color: rgba(96, 165, 250, 0.55);
  color: #bfdbfe;
}

.retry-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.msg-status {
  font-size: 12px;
  color: #93c5fd;
}

.msg-status.error {
  color: #fca5a5;
}

.typing-bubble {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-width: 58px;
}

.typing-bubble span {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #bfdbfe;
  animation: typing-dot 1s infinite ease-in-out;
}

.typing-bubble span:nth-child(2) {
  animation-delay: 0.2s;
}

.typing-bubble span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes typing-dot {
  0%, 80%, 100% {
    transform: translateY(0);
    opacity: 0.45;
  }
  40% {
    transform: translateY(-4px);
    opacity: 1;
  }
}

.chat-input { border-top: 1px solid rgba(96, 165, 250, 0.22); padding: 10px; display: grid; grid-template-columns: 1fr auto; gap: 10px; }
.chat-input textarea {
  width: 100%;
  min-height: 74px;
  max-height: 220px;
  resize: vertical;
  border: 1px solid rgba(96, 165, 250, 0.36);
  border-radius: 8px;
  padding: 10px;
  font-size: 13px;
  color: #e2e8f0;
  background: rgba(15, 23, 42, 0.7);
}
.chat-input textarea:focus { outline: none; box-shadow: 0 0 0 2px rgba(59,130,246,.25); }
.empty-tip { color: var(--text-sub); font-size: 13px; margin: 12px 4px; }
.btn { border: none; border-radius: 6px; height: 36px; padding: 0 14px; cursor: pointer; font-size: 13px; }
.btn-primary { background: linear-gradient(135deg, #2563eb, #3b82f6); color: #fff; box-shadow: 0 6px 14px rgba(37, 99, 235, 0.35); }
.btn-secondary { background: rgba(30, 41, 59, 0.8); color: #dbeafe; border: 1px solid rgba(96, 165, 250, 0.4); }
.btn-secondary:hover { background: rgba(30, 64, 175, 0.4); }

.avatar-file-input {
  display: none;
}

@media (max-width: 980px) {
  .ai-page { grid-template-columns: 1fr; }
  .bubble { max-width: 85%; }
}
</style>
