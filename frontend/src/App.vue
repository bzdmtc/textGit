<script setup lang="ts">
import { onMounted, watch } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useChatStore } from '@/stores/chat'

const auth = useAuthStore()
const chat = useChatStore()

onMounted(() => {
  if (auth.isLoggedIn) {
    void chat.init()
  }
})

watch(
  () => auth.isLoggedIn,
  (loggedIn) => {
    if (loggedIn) {
      void chat.init()
    } else {
      chat.reset()
    }
  },
)
</script>

<template>
  <router-view />
</template>
