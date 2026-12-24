<template>
  <q-dialog v-model="open" :maximized="$q.screen.xs" @show="fetchMessages">
    <q-card class="chat">
      <div class="chat__head">
        <h2 class="title-md">{{ room.otherUsername }}</h2>
        <q-btn
          v-close-popup
          flat
          round
          :icon="symRoundedClose"
          aria-label="닫기"
        />
      </div>

      <div ref="chatBody" class="chat__body">
        <q-chat-message
          v-for="msg in messages"
          :key="msg.id"
          :text="[msg.content]"
          :sent="isSent(msg)"
          :stamp="stamp(msg)"
          :bg-color="isSent(msg) ? 'dark' : 'grey-3'"
          :text-color="isSent(msg) ? 'white' : 'dark'"
        />
      </div>

      <form class="chat__foot" @submit.prevent="onSend">
        <q-input
          v-model="newMessage"
          outlined
          dense
          class="col"
          placeholder="메시지 입력"
          aria-label="메시지 입력"
        />
        <q-btn
          type="submit"
          round
          unelevated
          color="primary"
          :icon="symRoundedSend"
          aria-label="보내기"
          :loading="sending"
        />
      </form>
    </q-card>
  </q-dialog>
</template>

<script setup>
import { nextTick, ref } from 'vue'
import {
  symRoundedClose,
  symRoundedSend,
} from '@quasar/extras/material-symbols-rounded'
import { getMessagesByRoomId, sendMessage } from 'src/api/messages'
import { useStorageStore } from 'stores/app'

const props = defineProps({
  room: { type: Object, required: true },
})
const open = defineModel({ type: Boolean, default: false })

const storage = useStorageStore()
const newMessage = ref('')
const messages = ref([])
const chatBody = ref(null)
const sending = ref(false)

const isSent = msg => msg.senderId == storage.getUserId

const stamp = msg => {
  const time = new Date(msg.createdAt).toLocaleTimeString('ko-KR', {
    hour: '2-digit',
    minute: '2-digit',
  })
  return isSent(msg) && msg.isRead !== 'Y' ? `${time} · 안 읽음` : time
}

const fetchMessages = async () => {
  try {
    const { data } = await getMessagesByRoomId(props.room.id)
    messages.value = data
    await nextTick() // DOM 업데이트 후 스크롤 이동
    if (chatBody.value) chatBody.value.scrollTop = chatBody.value.scrollHeight
  } catch (error) {
    console.error(error)
  }
}

const onSend = async () => {
  if (!newMessage.value.trim()) return
  sending.value = true
  try {
    await sendMessage({
      senderId: storage.getUserId,
      receiverId: props.room.otherUserId,
      content: newMessage.value,
    })
    newMessage.value = ''
    await fetchMessages()
  } catch (error) {
    console.error(error)
  } finally {
    sending.value = false
  }
}
</script>

<style lang="scss" scoped>
.chat {
  display: flex;
  flex-direction: column;
  width: 460px;
  height: 640px;

  &__head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px 16px 16px 24px;
    border-bottom: 1px solid var(--line);
  }

  &__body {
    flex: 1;
    overflow-y: auto;
    padding: 20px;
  }

  &__foot {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 14px 16px;
    border-top: 1px solid var(--line);
  }
}

@media (max-width: $breakpoint-xs-max) {
  .chat {
    width: 100%;
    height: 100%;
    border-radius: 0;
  }
}
</style>
