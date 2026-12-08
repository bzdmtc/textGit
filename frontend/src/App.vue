<script setup lang="ts">
import { onMounted, watch } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useChatStore } from '@/stores/chat'

const auth = useAuthStore()
const chat = useChatStore()

onMounted(() => {
  if (auth.isLoggedIn) {
    void chat.init()  // 第 1 步（打开窗口）：登录后初始化聊天
  }
})

watch(
  () => auth.isLoggedIn,
  (loggedIn) => {
    if (loggedIn) {
      void chat.init()  // 第 1 步（窗口加载）：登录后重新初始化聊天
    } else {
      chat.reset()
    }
  },
)
</script>

<template>
  <router-view />
</template>
