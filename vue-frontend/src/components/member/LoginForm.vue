<script setup>
defineProps({
  form: {
    type: Object,
    required: true
  },
  loading: {
    type: Boolean,
    required: true
  }
})

defineEmits(['submit'])
</script>

<template>
  <form @submit.prevent="$emit('submit')">
    <input v-model.trim="form.loginId" placeholder="아이디" required />
    <input v-model="form.password" placeholder="비밀번호" type="password" required />
    <button :disabled="loading">로그인</button>
  </form>
</template>
