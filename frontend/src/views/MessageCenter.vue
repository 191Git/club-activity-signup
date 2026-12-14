<template>
  <div class="page">
    <div class="head">
      <h2>我的私信</h2>
      <p class="text-muted">匿名交流：对方回复前只能发送一条私信</p>
    </div>

    <div class="chat-layout">
      <aside class="conversations">
        <div class="side-title">会话</div>
        <div v-if="conversations.length === 0" class="text-muted side-empty">暂无私信</div>
        <button
          v-for="item in conversations"
          :key="item.peerRef"
          class="conv-item"
          :class="{ active: item.peerRef === peerId }"
          @click="openConversation(item.peerRef, item.nickname)"
        >
          <div class="conv-top">
            <span class="conv-name" :class="{ system: item.system }">{{ item.system ? '系统通知' : item.nickname }}</span>
            <span class="conv-time">{{ item.createdAtText }}</span>
          </div>
          <div class="conv-bottom">
            <span class="conv-last">{{ item.lastContent }}</span>
            <el-badge v-if="item.unreadCount > 0" :value="item.unreadCount" />
          </div>
        </button>
      </aside>

      <section class="chat">
        <div class="chat-head">
          <span class="chat-peer">{{ peerNickname || '选择一个会话' }}</span>
        </div>

        <div class="messages">
          <div v-if="messages.length === 0" class="text-muted empty">还没有消息</div>
          <div v-for="msg in messages" :key="msg.id" class="msg-row" :class="{ mine: msg.mine }">
            <div class="bubble" :class="{ system: msg.system }">
              <div class="msg-nick">{{ msg.system ? '系统通知' : msg.nickname }}</div>
              <div class="msg-content">{{ msg.content }}</div>
              <div class="msg-time">{{ msg.createdAtText }}</div>
            </div>
          </div>
        </div>

        <div class="compose">
          <template v-if="systemNote">
            <el-input disabled placeholder="系统通知不可回复" />
            <div class="compose-tip">系统通知不可回复</div>
          </template>
          <template v-else>
            <el-input
              v-model="text"
              type="textarea"
              :rows="2"
              maxlength="500"
              show-word-limit
              placeholder="对方回复前只能发送一条私信"
            />
            <el-button type="primary" :loading="sending" :disabled="!peerId || !text.trim()" @click="send">
              发送
            </el-button>
          </template>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchConversations, fetchMessages, sendMessage } from '../api/social'

const route = useRoute()
const conversations = ref([])
const messages = ref([])
const peerId = ref(null)
const peerNickname = ref('')
const systemNote = ref(false)
const text = ref('')
const sending = ref(false)

async function loadConversations() {
  try {
    const res = await fetchConversations()
    conversations.value = res.data || []
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function openConversation(peer, nickname) {
  peerId.value = peer
  peerNickname.value = nickname || '匿名同学'
  try {
    const res = await fetchMessages(peer)
    messages.value = res.data || []
    const conv = conversations.value.find((item) => item.peerRef === peer)
    const last = messages.value[messages.value.length - 1]
    systemNote.value = Boolean((conv && conv.system) || (last && last.system))
    if (systemNote.value) {
      peerNickname.value = '系统通知'
    }
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function send() {
  if (!peerId.value || !text.value.trim()) return
  sending.value = true
  try {
    await sendMessage({ toUserId: peerId.value, content: text.value.trim() })
    text.value = ''
    await openConversation(peerId.value, peerNickname.value)
    await loadConversations()
  } catch (e) {
    // 后端 400：对方回复前只能发送一条私信 / 无法向该用户发送私信
    ElMessage.error(e.message)
  } finally {
    sending.value = false
  }
}

onMounted(async () => {
  await loadConversations()
  const peer = route.query.peer ? Number(route.query.peer) : null
  if (peer) {
    const nickname = typeof route.query.nickname === 'string' ? route.query.nickname : ''
    await openConversation(peer, nickname)
  }
})
</script>

<style scoped>
.head h2 {
  margin: 0 0 4px;
  color: #10243a;
}

.chat-layout {
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr);
  gap: 16px;
  margin-top: 18px;
}

@media (max-width: 820px) {
  .chat-layout {
    grid-template-columns: 1fr;
  }
}

.conversations {
  background: #fff;
  border: 1px solid #e6ebf2;
  border-radius: 12px;
  padding: 12px;
  max-height: 560px;
  overflow: auto;
}

.side-title {
  font-weight: 600;
  color: #123a5e;
  padding: 6px 8px 10px;
}

.side-empty {
  padding: 10px 8px;
  font-size: 13px;
}

.conv-item {
  width: 100%;
  text-align: left;
  border: 0;
  background: transparent;
  border-radius: 8px;
  padding: 10px;
  cursor: pointer;
}

.conv-item:hover,
.conv-item.active {
  background: #eef3f8;
}

.conv-top,
.conv-bottom {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  align-items: center;
}

.conv-name {
  font-size: 14px;
  color: #10243a;
}

.conv-name.system {
  color: #b45309;
  font-weight: 600;
}

.conv-time {
  font-size: 11.5px;
  color: #8a97a8;
}

.conv-last {
  font-size: 12.5px;
  color: #55677c;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 180px;
}

.chat {
  background: #fff;
  border: 1px solid #e6ebf2;
  border-radius: 12px;
  padding: 14px;
  display: flex;
  flex-direction: column;
  min-height: 560px;
}

.chat-head {
  border-bottom: 1px solid #eef2f7;
  padding-bottom: 10px;
  font-weight: 600;
  color: #123a5e;
}

.messages {
  flex: 1;
  overflow: auto;
  padding: 14px 4px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.empty {
  text-align: center;
  padding-top: 60px;
  font-size: 13px;
}

.msg-row {
  display: flex;
}

.msg-row.mine {
  justify-content: flex-end;
}

.bubble {
  max-width: 70%;
  background: #f1f5fa;
  border-radius: 10px;
  padding: 8px 12px;
}

.msg-row.mine .bubble {
  background: #123a5e;
  color: #fff;
}

.msg-row:not(.mine) .bubble.system {
  background: #fff7e6;
  border: 1px solid #f3d9a4;
}

.compose-tip {
  font-size: 12.5px;
  color: #8a97a8;
  text-align: center;
}

.msg-nick {
  font-size: 11.5px;
  opacity: 0.7;
  margin-bottom: 3px;
}

.msg-content {
  font-size: 14px;
  line-height: 1.6;
  word-break: break-word;
}

.msg-time {
  font-size: 11px;
  opacity: 0.6;
  margin-top: 4px;
  text-align: right;
}

.compose {
  border-top: 1px solid #eef2f7;
  padding-top: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.compose .el-button {
  align-self: flex-end;
}
</style>
