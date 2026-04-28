<script setup>
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { getStoredSession } from '@/api/sessionStorage'
import AppHeader from '@/components/layout/AppHeader.vue'

const session = getStoredSession()
const isLoggedIn = computed(() => Boolean(session.accessToken))
const connectedName = computed(() => session.name || session.loginId || '사용자')
const homeRoute = computed(() => (isLoggedIn.value ? { name: 'boards' } : { name: 'login' }))
</script>

<template>
  <main class="shell">
    <AppHeader title="페이지를 찾을 수 없습니다" :is-logged-in="isLoggedIn" :connected-name="connectedName" />

    <section class="not-found">
      <p class="not-found-code">404</p>
      <h2>요청한 페이지가 없습니다.</h2>
      <p>주소를 다시 확인하거나, 사용 가능한 화면으로 이동해 주세요.</p>
      <RouterLink class="button-link" :to="homeRoute">돌아가기</RouterLink>
    </section>
  </main>
</template>
