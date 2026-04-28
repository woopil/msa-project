<script setup>
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import {
  createManagedPopup,
  deleteManagedPopup,
  fetchManagedPopups,
  updateManagedPopup
} from '@/api/popupApi'
import { isAuthError } from '@/api/httpClient'
import { logoutMember, refreshMemberToken } from '@/api/memberApi'
import { getRoleLabel, isAdminRole } from '@/api/roleUtils'
import { clearSession, getStoredSession, saveSession } from '@/api/sessionStorage'
import NoticeBanner from '@/components/feedback/NoticeBanner.vue'
import AppHeader from '@/components/layout/AppHeader.vue'

const router = useRouter()
const session = reactive(getStoredSession())
const popups = ref([])
const loading = ref(false)
const actionLoading = ref(false)
const editingId = ref(null)
const deleteTarget = ref(null)
const notice = ref('')
const error = ref('')
const statusNow = ref(new Date())
let popupRefreshTimer = null
const form = reactive({
  title: '',
  content: '',
  active: true,
  audience: 'ALL',
  displayFrom: toCurrentDateTimeInput(),
  displayUntil: toCurrentDateTimeInput()
})
const hourOptions = Array.from({ length: 24 }, (_, index) => String(index).padStart(2, '0'))
const minuteOptions = Array.from({ length: 60 }, (_, index) => String(index).padStart(2, '0'))

const isLoggedIn = computed(() => Boolean(session.accessToken))
const isAdmin = computed(() => isAdminRole(session.role))
const connectedName = computed(() => session.name || session.loginId || '사용자')
const roleLabel = computed(() => getRoleLabel(session.role))
const formModeLabel = computed(() => (editingId.value ? '팝업 수정' : '팝업 등록'))
const popupRows = computed(() => popups.value.map(popup => ({
  ...popup,
  statusLabel: getPopupStatus(popup)
})))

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

function toPayload() {
  return {
    title: form.title.trim(),
    content: form.content.trim(),
    active: form.active,
    audience: form.audience,
    displayFrom: form.displayFrom || null,
    displayUntil: form.displayUntil || null
  }
}

function isInvalidDisplayPeriod() {
  return Boolean(
    form.displayFrom
    && form.displayUntil
    && new Date(form.displayUntil) < new Date(form.displayFrom)
  )
}

function resetForm() {
  editingId.value = null
  form.title = ''
  form.content = ''
  form.active = true
  form.audience = 'ALL'
  form.displayFrom = toCurrentDateTimeInput()
  form.displayUntil = toCurrentDateTimeInput()
}

async function refreshSessionOnPageLoad() {
  if (!session.refreshToken) return true

  try {
    const tokens = await refreshMemberToken(session.refreshToken)
    const nextSession = {
      ...tokens,
      loginId: tokens.loginId || session.loginId,
      name: tokens.name || session.name,
      memberId: tokens.memberId || session.memberId,
      role: tokens.role || session.role
    }
    Object.assign(session, nextSession)
    saveSession(nextSession)
    return true
  } catch (err) {
    if (isAuthError(err)) {
      clearSession()
      await router.push({ name: 'login', query: { expired: '1' } })
      return false
    }

    setError(err)
    return true
  }
}

async function loadPopups(showLoading = true) {
  if (showLoading) loading.value = true
  try {
    statusNow.value = new Date()
    popups.value = await fetchManagedPopups(session.accessToken)
  } catch (err) {
    if (isAuthError(err)) return
    setError(err)
  } finally {
    if (showLoading) loading.value = false
  }
}

async function savePopup() {
  if (isInvalidDisplayPeriod()) {
    setError('종료 시간은 시작 시간보다 빠를 수 없습니다.')
    return
  }

  actionLoading.value = true
  try {
    if (editingId.value) {
      await updateManagedPopup(editingId.value, toPayload(), session.accessToken)
      setNotice('팝업을 수정했습니다.')
    } else {
      await createManagedPopup(toPayload(), session.accessToken)
      setNotice('팝업을 등록했습니다.')
    }
    resetForm()
    await loadPopups()
  } catch (err) {
    if (isAuthError(err)) return
    setError(err)
  } finally {
    actionLoading.value = false
  }
}

function editPopup(popup) {
  editingId.value = popup.id
  form.title = popup.title
  form.content = popup.content
  form.active = popup.active
  form.audience = popup.audience || 'ALL'
  form.displayFrom = toDateTimeInput(popup.displayFrom)
  form.displayUntil = toDateTimeInput(popup.displayUntil)
}

function askDelete(popup) {
  deleteTarget.value = popup
}

function cancelDelete() {
  deleteTarget.value = null
}

async function confirmDelete() {
  if (!deleteTarget.value) return

  actionLoading.value = true
  try {
    const deletedId = deleteTarget.value.id
    await deleteManagedPopup(deletedId, session.accessToken)
    setNotice('팝업을 삭제했습니다.')
    cancelDelete()
    if (editingId.value === deletedId) resetForm()
    await loadPopups()
  } catch (err) {
    if (isAuthError(err)) return
    setError(err)
  } finally {
    actionLoading.value = false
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
  await router.push({ name: 'login' })
}

function toDateTimeInput(value) {
  return value ? value.slice(0, 16) : ''
}

function toCurrentDateTimeInput() {
  const now = new Date()
  now.setSeconds(0, 0)
  const localNow = new Date(now.getTime() - now.getTimezoneOffset() * 60000)
  return localNow.toISOString().slice(0, 16)
}

function fillCurrentDateTime(field) {
  if (!form[field]) {
    form[field] = toCurrentDateTimeInput()
  }
}

function getDatePart(field) {
  return form[field] ? form[field].slice(0, 10) : ''
}

function getHourPart(field) {
  return String(getDateTimeParts(field).hour).padStart(2, '0')
}

function getMinutePart(field) {
  return String(getDateTimeParts(field).minute).padStart(2, '0')
}

function getDateTimeParts(field) {
  const value = form[field] || toCurrentDateTimeInput()
  const [date, time = '00:00'] = value.split('T')
  const [hour = '0', minute = '0'] = time.split(':')

  return {
    date,
    hour: Number(hour),
    minute: Number(minute)
  }
}

function updateDateTimePart(field, part, value) {
  const parts = getDateTimeParts(field)

  if (part === 'date') {
    if (!value) {
      form[field] = ''
      return
    }
    parts.date = value
  }

  if (part === 'hour') {
    parts.hour = Number(value)
  }

  if (part === 'minute') {
    parts.minute = Number(value)
  }

  form[field] = `${parts.date}T${String(parts.hour).padStart(2, '0')}:${String(parts.minute).padStart(2, '0')}`
}

function formatDateTime(value) {
  return value ? value.replace('T', ' ').slice(0, 16) : '-'
}

function getPopupStatus(popup) {
  if (!popup.active) return '비활성'

  const now = statusNow.value
  if (popup.displayFrom && new Date(popup.displayFrom) > now) return '대기'
  if (popup.displayUntil && new Date(popup.displayUntil) < now) return '종료'
  return '노출 중'
}

function startPopupAutoRefresh() {
  popupRefreshTimer = window.setInterval(() => {
    statusNow.value = new Date()
    loadPopups(false)
  }, 5000)
}

function getAudienceLabel(audience) {
  const labels = {
    ALL: '전체',
    LOGIN: '로그인 화면',
    AUTHENTICATED: '로그인 후'
  }
  return labels[audience] || '전체'
}

function getCreatedByLabel(createdByLoginId) {
  return createdByLoginId || '-'
}

onMounted(async () => {
  window.addEventListener('session-updated', syncSession)
  const refreshed = await refreshSessionOnPageLoad()
  if (refreshed) {
    await loadPopups()
    startPopupAutoRefresh()
  }
})

onUnmounted(() => {
  window.removeEventListener('session-updated', syncSession)
  if (popupRefreshTimer) window.clearInterval(popupRefreshTimer)
})
</script>

<template>
  <main class="shell">
    <AppHeader
      title="팝업 관리"
      :is-logged-in="isLoggedIn"
      :connected-name="connectedName"
      :role-label="roleLabel"
      :is-admin="isAdmin"
    >
      <RouterLink class="button-link secondary" :to="{ name: 'boards' }">게시판</RouterLink>
      <RouterLink v-if="isAdmin" class="button-link secondary" :to="{ name: 'members' }">회원 관리</RouterLink>
      <button class="ghost" @click="logout">로그아웃</button>
    </AppHeader>
    <NoticeBanner :notice="notice" :error="error" />

    <section class="popup-admin-layout">
      <form class="panel popup-form" @submit.prevent="savePopup">
        <h2>{{ formModeLabel }}</h2>
        <input v-model="form.title" maxlength="120" placeholder="제목" required />
        <textarea v-model="form.content" maxlength="2000" placeholder="내용" required></textarea>
        <label class="checkbox-row">
          <input v-model="form.active" type="checkbox" />
          <span>활성화</span>
        </label>
        <select v-model="form.audience" aria-label="노출 대상">
          <option value="ALL">전체</option>
          <option value="LOGIN">로그인 화면</option>
          <option value="AUTHENTICATED">로그인 후</option>
        </select>
        <div class="date-grid">
          <label>
            <span>시작</span>
            <div class="datetime-control">
              <input
                :value="getDatePart('displayFrom')"
                type="date"
                aria-label="시작 날짜"
                @focus="fillCurrentDateTime('displayFrom')"
                @input="updateDateTimePart('displayFrom', 'date', $event.target.value)"
              />
              <select
                :value="getHourPart('displayFrom')"
                aria-label="시작 시간"
                @focus="fillCurrentDateTime('displayFrom')"
                @change="updateDateTimePart('displayFrom', 'hour', $event.target.value)"
              >
                <option v-for="hour in hourOptions" :key="`from-hour-${hour}`" :value="hour">
                  {{ hour }}시
                </option>
              </select>
              <select
                :value="getMinutePart('displayFrom')"
                aria-label="시작 분"
                @focus="fillCurrentDateTime('displayFrom')"
                @change="updateDateTimePart('displayFrom', 'minute', $event.target.value)"
              >
                <option v-for="minute in minuteOptions" :key="`from-minute-${minute}`" :value="minute">
                  {{ minute }}분
                </option>
              </select>
            </div>
          </label>
          <label>
            <span>종료</span>
            <div class="datetime-control">
              <input
                :value="getDatePart('displayUntil')"
                type="date"
                aria-label="종료 날짜"
                @focus="fillCurrentDateTime('displayUntil')"
                @input="updateDateTimePart('displayUntil', 'date', $event.target.value)"
              />
              <select
                :value="getHourPart('displayUntil')"
                aria-label="종료 시간"
                @focus="fillCurrentDateTime('displayUntil')"
                @change="updateDateTimePart('displayUntil', 'hour', $event.target.value)"
              >
                <option v-for="hour in hourOptions" :key="`until-hour-${hour}`" :value="hour">
                  {{ hour }}시
                </option>
              </select>
              <select
                :value="getMinutePart('displayUntil')"
                aria-label="종료 분"
                @focus="fillCurrentDateTime('displayUntil')"
                @change="updateDateTimePart('displayUntil', 'minute', $event.target.value)"
              >
                <option v-for="minute in minuteOptions" :key="`until-minute-${minute}`" :value="minute">
                  {{ minute }}분
                </option>
              </select>
            </div>
          </label>
        </div>
        <div class="row">
          <button type="submit" :disabled="actionLoading">{{ editingId ? '수정' : '등록' }}</button>
          <button class="ghost" type="button" :disabled="actionLoading" @click="resetForm">초기화</button>
        </div>
      </form>

      <section class="table-panel">
        <table class="data-table popup-table">
          <thead>
            <tr>
              <th>ID</th>
              <th>제목</th>
              <th>노출 대상</th>
              <th>작성자</th>
              <th>상태</th>
              <th>시작</th>
              <th>종료</th>
              <th>수정일</th>
              <th>관리</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="popupRows.length === 0">
              <td colspan="9" class="table-empty">
                {{ loading ? '조회 중입니다.' : '등록된 팝업이 없습니다.' }}
              </td>
            </tr>
            <tr v-for="popup in popupRows" :key="popup.id">
              <td>{{ popup.id }}</td>
              <td>{{ popup.title }}</td>
              <td>{{ getAudienceLabel(popup.audience) }}</td>
              <td>{{ getCreatedByLabel(popup.createdByLoginId) }}</td>
              <td>
                <span class="state-badge" :class="{ paused: popup.statusLabel !== '노출 중' }">
                  {{ popup.statusLabel }}
                </span>
              </td>
              <td>{{ formatDateTime(popup.displayFrom) }}</td>
              <td>{{ formatDateTime(popup.displayUntil) }}</td>
              <td>{{ formatDateTime(popup.updatedAt) }}</td>
              <td>
                <div class="row">
                  <button class="secondary" type="button" :disabled="actionLoading" @click="editPopup(popup)">
                    수정
                  </button>
                  <button class="ghost danger" type="button" :disabled="actionLoading" @click="askDelete(popup)">
                    삭제
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </section>
    </section>

    <div v-if="deleteTarget" class="modal-backdrop" @click.self="cancelDelete">
      <section class="modal" role="dialog" aria-modal="true" aria-labelledby="popup-delete-title">
        <p class="eyebrow">팝업 삭제</p>
        <h2 id="popup-delete-title">팝업을 삭제하시겠습니까?</h2>
        <div class="delete-target">
          <span>#{{ deleteTarget.id }}</span>
          <strong>{{ deleteTarget.title }}</strong>
        </div>
        <div class="modal-actions">
          <button class="ghost" type="button" :disabled="actionLoading" @click="cancelDelete">취소</button>
          <button class="danger-button" type="button" :disabled="actionLoading" @click="confirmDelete">삭제</button>
        </div>
      </section>
    </div>
  </main>
</template>
