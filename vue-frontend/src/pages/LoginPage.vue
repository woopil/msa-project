<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { loginMember, signupMember } from '@/api/memberApi'
import { fetchActivePopups } from '@/api/popupApi'
import { filterVisiblePopups, hidePopupToday } from '@/api/popupVisibility'
import { getStoredSession, saveSession } from '@/api/sessionStorage'
import NoticeBanner from '@/components/feedback/NoticeBanner.vue'
import MemberSidebar from '@/components/member/MemberSidebar.vue'
import PopupModal from '@/components/popup/PopupModal.vue'

const route = useRoute()
const router = useRouter()
const session = reactive(getStoredSession())
const notice = ref('')
const error = ref('')
const loading = ref(false)
const activeAuthTab = ref('login')
const activePopups = ref([])
const activePopupIndex = ref(0)

const signupForm = reactive({ loginId: '', password: '', name: '', email: '' })
const loginForm = reactive({ loginId: '', password: '' })
const currentPopup = computed(() => activePopups.value[activePopupIndex.value] || null)

function setNotice(message) {
  notice.value = message
  error.value = ''
}

function setError(err) {
  error.value = err instanceof Error ? err.message : String(err)
  notice.value = ''
}

function normalizeSignupForm() {
  signupForm.loginId = signupForm.loginId.trim()
  signupForm.name = signupForm.name.trim()
  signupForm.email = signupForm.email.trim()
}

function normalizeLoginForm() {
  loginForm.loginId = loginForm.loginId.trim()
}

async function signup() {
  loading.value = true
  try {
    normalizeSignupForm()
    const member = await signupMember(signupForm)
    setNotice(`회원가입 완료: ${member.loginId}`)
    activeAuthTab.value = 'login'
  } catch (err) {
    setError(err)
  } finally {
    loading.value = false
  }
}

async function login() {
  loading.value = true
  try {
    normalizeLoginForm()
    const tokens = await loginMember(loginForm)
    const nextSession = { ...tokens, loginId: tokens.loginId || loginForm.loginId }
    Object.assign(session, nextSession)
    saveSession(nextSession)
    await router.push({ name: 'boards' })
  } catch (err) {
    setError(err)
  } finally {
    loading.value = false
  }
}

async function loadLoginPopups() {
  try {
    activePopups.value = filterVisiblePopups(await fetchActivePopups('', 'LOGIN'))
    activePopupIndex.value = 0
  } catch {
    activePopups.value = []
  }
}

function closePopup(options = {}) {
  if (options.hideToday && currentPopup.value?.id) {
    hidePopupToday(currentPopup.value.id)
  }

  if (activePopupIndex.value + 1 < activePopups.value.length) {
    activePopupIndex.value += 1
    return
  }

  activePopups.value = []
  activePopupIndex.value = 0
}

function previousPopup(options = {}) {
  if (options.hideToday && currentPopup.value?.id) {
    hidePopupToday(currentPopup.value.id)
  }

  activePopupIndex.value = Math.max(0, activePopupIndex.value - 1)
}

onMounted(() => {
  if (route.query.expired === '1') {
    setNotice('로그인이 만료되었습니다. 다시 로그인해 주세요.')
  }
  loadLoginPopups()
})
</script>

<template>
  <main class="shell">
    <div class="auth-layout">
      <h1 class="auth-title">MSA Demo</h1>
      <NoticeBanner :notice="notice" :error="error" />
      <MemberSidebar
        v-model:active-tab="activeAuthTab"
        :signup-form="signupForm"
        :login-form="loginForm"
        :loading="loading"
        :show-session-actions="false"
        @signup="signup"
        @login="login"
      />
    </div>

    <PopupModal
      v-if="currentPopup"
      :popup="currentPopup"
      :current-index="activePopupIndex"
      :total-count="activePopups.length"
      @close="closePopup"
      @previous="previousPopup"
    />
  </main>
</template>
