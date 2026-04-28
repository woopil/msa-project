<script setup>
import { ref, watch } from 'vue'
import LoginForm from '@/components/member/LoginForm.vue'
import SignupForm from '@/components/member/SignupForm.vue'

const props = defineProps({
  signupForm: {
    type: Object,
    required: true
  },
  loginForm: {
    type: Object,
    required: true
  },
  loading: {
    type: Boolean,
    required: true
  },
  showSessionActions: {
    type: Boolean,
    default: true
  },
  activeTab: {
    type: String,
    default: 'login'
  }
})

const emit = defineEmits(['signup', 'login', 'refresh-token', 'logout', 'update:active-tab'])
const selectedTab = ref(props.activeTab)

watch(
  () => props.activeTab,
  (nextTab) => {
    selectedTab.value = nextTab
  }
)

function selectTab(tab) {
  selectedTab.value = tab
  emit('update:active-tab', tab)
}
</script>

<template>
  <aside class="member-auth">
    <section class="panel">
      <div class="tabs" role="tablist" aria-label="회원 인증">
        <button
          type="button"
          role="tab"
          :aria-selected="selectedTab === 'login'"
          :class="{ active: selectedTab === 'login' }"
          @click="selectTab('login')"
        >
          로그인
        </button>
        <button
          type="button"
          role="tab"
          :aria-selected="selectedTab === 'signup'"
          :class="{ active: selectedTab === 'signup' }"
          @click="selectTab('signup')"
        >
          회원가입
        </button>
      </div>

      <LoginForm
        v-if="selectedTab === 'login'"
        :form="loginForm"
        :loading="loading"
        @submit="$emit('login')"
      />
      <SignupForm
        v-if="selectedTab === 'signup'"
        :form="signupForm"
        :loading="loading"
        @submit="$emit('signup')"
      />
      <div v-if="showSessionActions" class="row">
        <button class="secondary" @click="$emit('refresh-token')">토큰 재발급</button>
        <button class="ghost" @click="$emit('logout')">로그아웃</button>
      </div>
    </section>
  </aside>
</template>
