<script setup>
defineProps({
  title: {
    type: String,
    default: 'MSA 게시판'
  },
  isLoggedIn: {
    type: Boolean,
    required: true
  },
  connectedName: {
    type: String,
    required: true
  },
  roleLabel: {
    type: String,
    default: ''
  },
  isAdmin: {
    type: Boolean,
    default: false
  }
})
</script>

<template>
  <header class="topbar">
    <div>
      <p class="eyebrow">MSA Demo</p>
      <h1>{{ title }}</h1>
    </div>
    <div class="topbar-actions">
      <div class="session-status">
        <span v-if="isLoggedIn" class="login-id">{{ connectedName }}님</span>
        <span v-if="isLoggedIn && (roleLabel || isAdmin)" class="role-badge">
          {{ roleLabel || '관리자' }}
        </span>
      </div>
      <slot />
    </div>
  </header>
</template>
