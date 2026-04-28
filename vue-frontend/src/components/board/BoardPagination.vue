<script setup>
defineProps({
  pageInfo: {
    type: Object,
    required: true
  },
  loading: {
    type: Boolean,
    required: true
  }
})

defineEmits(['change-page'])
</script>

<template>
  <nav class="pagination">
    <button :disabled="pageInfo.first || loading" @click="$emit('change-page', pageInfo.page - 1)">이전</button>
    <span>{{ pageInfo.page + 1 }} / {{ Math.max(pageInfo.totalPages, 1) }} · 총 {{ pageInfo.totalElements }}개</span>
    <button :disabled="pageInfo.last || loading" @click="$emit('change-page', pageInfo.page + 1)">다음</button>
  </nav>
</template>
