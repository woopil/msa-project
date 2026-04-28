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
    <input v-model.trim="form.name" placeholder="이름" required />
    <input v-model.trim="form.email" placeholder="이메일" type="email" required />
    <button :disabled="loading">회원가입</button>
  </form>
</template>
