<script setup>
const props = defineProps({
  filters: {
    type: Object,
    required: true
  },
  boardScope: {
    type: String,
    required: true
  }
})

const emit = defineEmits(['search', 'toggle-board-scope'])

function applyUpdatedAtSort() {
  props.filters.sortBy = 'updatedAt'
}

function submitSearch() {
  applyUpdatedAtSort()
  emit('search')
}
</script>

<template>
  <section class="toolbar">
    <input v-model="filters.keyword" placeholder="검색어" @keyup.enter="submitSearch" />
    <button @click="submitSearch">조회</button>
    <select v-model="filters.direction" @change="submitSearch">
      <option value="desc">최신순</option>
      <option value="asc">오래된순</option>
    </select>
    <button class="secondary" @click="$emit('toggle-board-scope')">
      {{ boardScope === 'mine' ? '전체글' : '내 글' }}
    </button>
  </section>
</template>
