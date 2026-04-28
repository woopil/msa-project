<script setup>
defineProps({
  boardForm: {
    type: Object,
    required: true
  },
  loading: {
    type: Boolean,
    required: true
  },
  isLoggedIn: {
    type: Boolean,
    required: true
  }
})

defineEmits(['create'])
</script>

<template>
  <section class="panel">
    <h2>게시글 작성</h2>
    <form class="compose" @submit.prevent="$emit('create')">
      <input v-model="boardForm.title" placeholder="제목" maxlength="200" required />
      <textarea v-model="boardForm.content" placeholder="내용" maxlength="5000" required></textarea>
      <button :disabled="loading || !isLoggedIn">작성</button>
    </form>
  </section>
</template>
