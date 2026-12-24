<template>
  <router-view />
</template>

<script setup>
import { onMounted, onUnmounted } from 'vue'
import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import { hostUrl } from 'src/utils/format'

let stompClient = null

onMounted(() => {
  stompClient = new Client({
    webSocketFactory: () => new SockJS(hostUrl('/ws-connection')),
    reconnectDelay: 5000,
    connectHeaders: { 'client-type': 'SERVICE' },
  })

  // 연결만 맺어두면 백엔드 SessionConnectedEvent가 자동으로 카운트함
  stompClient.activate()
})

onUnmounted(() => {
  if (stompClient) {
    stompClient.deactivate()
  }
})
</script>
