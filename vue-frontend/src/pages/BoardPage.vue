<script setup>
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { createBoardPost, deleteBoardPost, fetchBoards, fetchMyBoards, updateBoardPost } from '@/api/boardApi'
import { isAuthError } from '@/api/httpClient'
import { logoutMember, refreshMemberToken } from '@/api/memberApi'
import { fetchActivePopups } from '@/api/popupApi'
import { filterVisiblePopups, hidePopupToday } from '@/api/popupVisibility'
import { canManagePopups, getRoleLabel, isAdminRole } from '@/api/roleUtils'
import { clearSession, getStoredSession, saveSession } from '@/api/sessionStorage'
import BoardComposer from '@/components/board/BoardComposer.vue'
import BoardList from '@/components/board/BoardList.vue'
import BoardPagination from '@/components/board/BoardPagination.vue'
import BoardToolbar from '@/components/board/BoardToolbar.vue'
import NoticeBanner from '@/components/feedback/NoticeBanner.vue'
import AppHeader from '@/components/layout/AppHeader.vue'
import PopupModal from '@/components/popup/PopupModal.vue'

const router = useRouter()
const session = reactive(getStoredSession())
const notice = ref('')
const error = ref('')
const listLoading = ref(false)
const sessionLoading = ref(false)
const createLoading = ref(false)
const boardActionLoading = ref(false)
const boards = ref([])
const boardScope = ref('all')
const activePopups = ref([])
const activePopupIndex = ref(0)

const boardForm = reactive({ title: '', content: '' })
const filters = reactive({ page: 0, size: 10, keyword: '', sortBy: 'updatedAt', direction: 'desc' })
const pageInfo = reactive({ page: 0, totalPages: 0, totalElements: 0, first: true, last: true })

const isLoggedIn = computed(() => Boolean(session.accessToken))
const connectedName = computed(() => session.name || session.loginId || '사용자')
const currentMemberId = computed(() => session.memberId || '')
const isAdmin = computed(() => isAdminRole(session.role))
const canManagePopup = computed(() => canManagePopups(session.role))
const roleLabel = computed(() => getRoleLabel(session.role))
const currentPopup = computed(() => activePopups.value[activePopupIndex.value] || null)

function syncSession(event) {
  Object.assign(session, event.detail || getStoredSession())
}

function setNotice(message) {
  notice.value = message
  error.value = ''
}

function setError(err) {
  error.value = err instanceof Error ? err.message : String(err)
  notice.value = ''
}

async function refreshToken() {
  if (!session.refreshToken) {
    setError('저장된 refresh token이 없습니다.')
    return
  }
  sessionLoading.value = true
  try {
    const tokens = await refreshMemberToken(session.refreshToken)
    const nextSession = {
      ...tokens,
      loginId: tokens.loginId || session.loginId,
      name: tokens.name || session.name,
      role: tokens.role || session.role
    }
    Object.assign(session, nextSession)
    saveSession(nextSession)
    setNotice('토큰을 재발급했습니다.')
  } catch (err) {
    if (isAuthError(err)) return
    setError(err)
  } finally {
    sessionLoading.value = false
  }
}

async function refreshSessionOnPageLoad() {
  if (!session.refreshToken) return

  try {
    const tokens = await refreshMemberToken(session.refreshToken)
    const nextSession = {
      ...tokens,
      loginId: tokens.loginId || session.loginId,
      name: tokens.name || session.name,
      role: tokens.role || session.role
    }
    Object.assign(session, nextSession)
    saveSession(nextSession)
  } catch (err) {
    if (isAuthError(err)) {
      clearSession()
      await router.push({ name: 'login', query: { expired: '1' } })
      return
    }
    setError(err)
  }
}

async function logout() {
  try {
    if (session.accessToken) {
      await logoutMember(session.accessToken)
    }
  } catch {
    // Local logout still clears stale tokens.
  }
  clearSession()
  Object.assign(session, { accessToken: '', refreshToken: '', loginId: '', name: '', memberId: '', role: '' })
  boards.value = []
  await router.push({ name: 'login' })
}

async function loadBoards(page = filters.page) {
  if (!isLoggedIn.value) {
    await router.push({ name: 'login' })
    return
  }
  listLoading.value = true
  filters.page = page
  try {
    const result = await fetchBoards(filters, session.accessToken)
    boards.value = result.content
    Object.assign(pageInfo, result)
  } catch (err) {
    if (isAuthError(err)) return
    setError(err)
  } finally {
    listLoading.value = false
  }
}

async function loadActivePopups() {
  try {
    activePopups.value = filterVisiblePopups(await fetchActivePopups(session.accessToken, 'AUTHENTICATED'))
    activePopupIndex.value = 0
  } catch (err) {
    if (isAuthError(err)) return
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

async function loadMyBoards(page = filters.page) {
  if (!isLoggedIn.value) {
    await router.push({ name: 'login' })
    return
  }
  listLoading.value = true
  filters.page = page
  try {
    const result = await fetchMyBoards(filters, session.accessToken)
    boards.value = result.content
    Object.assign(pageInfo, result)
  } catch (err) {
    if (isAuthError(err)) return
    setError(err)
  } finally {
    listLoading.value = false
  }
}

function loadCurrentBoardScope(page = filters.page) {
  return boardScope.value === 'mine' ? loadMyBoards(page) : loadBoards(page)
}

function toggleBoardScope() {
  boardScope.value = boardScope.value === 'mine' ? 'all' : 'mine'
  loadCurrentBoardScope(0)
}

async function createBoard() {
  if (!isLoggedIn.value) {
    await router.push({ name: 'login' })
    return
  }
  createLoading.value = true
  try {
    await createBoardPost(boardForm, session.accessToken)
    boardForm.title = ''
    boardForm.content = ''
    setNotice('게시글을 작성했습니다.')
    await loadCurrentBoardScope(0)
  } catch (err) {
    if (isAuthError(err)) return
    setError(err)
  } finally {
    createLoading.value = false
  }
}

async function updateBoard({ id, title, content, done }) {
  boardActionLoading.value = true
  try {
    await updateBoardPost(id, { title, content }, session.accessToken)
    setNotice('게시글을 수정했습니다.')
    if (done) done()
    await loadCurrentBoardScope()
  } catch (err) {
    if (isAuthError(err)) return
    setError(err)
  } finally {
    boardActionLoading.value = false
  }
}

async function deleteBoard(id) {
  boardActionLoading.value = true
  try {
    await deleteBoardPost(id, session.accessToken)
    setNotice('게시글을 삭제했습니다.')
    await loadCurrentBoardScope()
  } catch (err) {
    if (isAuthError(err)) return
    setError(err)
  } finally {
    boardActionLoading.value = false
  }
}

onMounted(async () => {
  window.addEventListener('session-updated', syncSession)
  await refreshSessionOnPageLoad()
  await loadActivePopups()
  await loadCurrentBoardScope()
})

onUnmounted(() => {
  window.removeEventListener('session-updated', syncSession)
})
</script>

<template>
  <main class="shell">
    <AppHeader
      title="MSA 게시판"
      :is-logged-in="isLoggedIn"
      :connected-name="connectedName"
      :role-label="roleLabel"
      :is-admin="isAdmin"
    >
      <RouterLink v-if="isAdmin" class="button-link secondary" :to="{ name: 'members' }">회원 관리</RouterLink>
      <RouterLink v-if="canManagePopup" class="button-link secondary" :to="{ name: 'popups' }">팝업 관리</RouterLink>
      <button class="secondary" :disabled="sessionLoading" @click="refreshToken">토큰 재발급</button>
      <button class="ghost" @click="logout">로그아웃</button>
    </AppHeader>
    <NoticeBanner :notice="notice" :error="error" />

    <section class="content">
      <BoardComposer
        :board-form="boardForm"
        :loading="createLoading"
        :is-logged-in="isLoggedIn"
        @create="createBoard"
      />
      <BoardToolbar
        :filters="filters"
        :board-scope="boardScope"
        @search="loadCurrentBoardScope(0)"
        @toggle-board-scope="toggleBoardScope"
      />
      <BoardList
        :boards="boards"
        :loading="boardActionLoading"
        :current-member-id="currentMemberId"
        :is-admin="isAdmin"
        @update-board="updateBoard"
        @delete-board="deleteBoard"
      />
      <BoardPagination :page-info="pageInfo" :loading="listLoading" @change-page="loadCurrentBoardScope" />
    </section>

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
