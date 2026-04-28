<script setup>
defineProps({
  notice: {
    type: String,
    default: ''
  },
  error: {
    type: String,
    default: ''
  }
})
</script>

<template>
  <section v-if="notice || error" class="notice" :class="{ error }">{{ error || notice }}</section>
</template>
