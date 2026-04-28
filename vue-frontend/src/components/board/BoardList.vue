<script setup>
import { reactive, ref } from 'vue'

const props = defineProps({
  boards: {
    type: Array,
    required: true
  },
  loading: {
    type: Boolean,
    required: true
  },
  currentMemberId: {
    type: [String, Number],
    default: ''
  },
  isAdmin: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['delete-board', 'update-board'])

const editingBoardId = ref(null)
const deleteTarget = ref(null)
const editForm = reactive({ title: '', content: '' })

function startEdit(board) {
  editingBoardId.value = board.id
  editForm.title = board.title
  editForm.content = board.content
}

function cancelEdit() {
  editingBoardId.value = null
  editForm.title = ''
  editForm.content = ''
}

function submitEdit(id) {
  emit('update-board', {
    id,
    title: editForm.title,
    content: editForm.content,
    done: cancelEdit
  })
}

function confirmDelete(board) {
  deleteTarget.value = board
}

function cancelDelete() {
  deleteTarget.value = null
}

function deleteBoard() {
  if (!deleteTarget.value) return
  emit('delete-board', deleteTarget.value.id)
  cancelDelete()
}

function isMyBoard(board) {
  return String(board.writerId) === String(props.currentMemberId)
}

function canDeleteBoard(board) {
  return props.isAdmin || isMyBoard(board)
}

function displayBoardTime(board) {
  const dateTime = board.updatedAt || board.createdAt
  if (!dateTime) return ''

  return dateTime.replace('T', ' ').slice(0, 19)
}
</script>

<template>
  <article v-if="boards.length === 0" class="empty">게시글이 없습니다.</article>
  <article v-for="board in boards" :key="board.id" class="board">
    <div class="meta">
      #{{ board.id }} · {{ board.writerName }} · {{ displayBoardTime(board) }}
      <span v-if="isMyBoard(board)" class="my-board-badge">내 글</span>
    </div>
    <form v-if="editingBoardId === board.id" class="edit-form" @submit.prevent="submitEdit(board.id)">
      <input v-model="editForm.title" placeholder="제목" maxlength="200" required />
      <textarea v-model="editForm.content" placeholder="내용" maxlength="5000" required></textarea>
      <div class="row">
        <button :disabled="loading">저장</button>
        <button class="ghost" type="button" :disabled="loading" @click="cancelEdit">취소</button>
      </div>
    </form>
    <template v-else>
      <h3>{{ board.title }}</h3>
      <p>{{ board.content }}</p>
      <div v-if="canDeleteBoard(board)" class="row">
        <button v-if="isMyBoard(board)" class="secondary" :disabled="loading" @click="startEdit(board)">수정</button>
        <button class="ghost danger" :disabled="loading" @click="confirmDelete(board)">삭제</button>
      </div>
    </template>
  </article>

  <div v-if="deleteTarget" class="modal-backdrop" @click.self="cancelDelete">
    <section class="modal" role="dialog" aria-modal="true" aria-labelledby="delete-modal-title">
      <p class="eyebrow">게시글 삭제</p>
      <h2 id="delete-modal-title">정말 삭제하시겠습니까?</h2>
      <p class="modal-copy">
        삭제한 게시글은 복구할 수 없습니다.
      </p>
      <div class="delete-target">
        <span>#{{ deleteTarget.id }}</span>
        <strong>{{ deleteTarget.title }}</strong>
      </div>
      <div class="modal-actions">
        <button class="ghost" type="button" :disabled="loading" @click="cancelDelete">취소</button>
        <button class="danger-button" type="button" :disabled="loading" @click="deleteBoard">삭제</button>
      </div>
    </section>
  </div>
</template>
