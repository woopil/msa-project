<script setup>
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import {
  deleteManagedMember,
  fetchManagedMemberStatusHistories,
  fetchManagedMembers,
  logoutMember,
  refreshMemberToken,
  restoreManagedMember,
  updateManagedMemberRole,
  updateManagedMemberSuspension
} from '@/api/memberApi'
import { isAuthError } from '@/api/httpClient'
import { getRoleLabel, isAdminRole } from '@/api/roleUtils'
import { clearSession, getStoredSession, saveSession } from '@/api/sessionStorage'
import NoticeBanner from '@/components/feedback/NoticeBanner.vue'
import AppHeader from '@/components/layout/AppHeader.vue'

const router = useRouter()
const session = reactive(getStoredSession())
const members = ref([])
const keyword = ref('')
const memberScope = ref('active')
const loading = ref(false)
const actionLoading = ref(false)
const deleteTarget = ref(null)
const restoreTarget = ref(null)
const roleTarget = ref(null)
const suspensionTarget = ref(null)
const historyTarget = ref(null)
const statusHistories = ref([])
const roleSelectResetKey = ref(0)
const notice = ref('')
const error = ref('')

const isLoggedIn = computed(() => Boolean(session.accessToken))
const isAdmin = computed(() => isAdminRole(session.role))
const connectedName = computed(() => session.name || session.loginId || '사용자')
const currentMemberId = computed(() => String(session.memberId || ''))
const roleLabel = computed(() => getRoleLabel(session.role))
const isDeletedScope = computed(() => memberScope.value === 'deleted')
const isSuspendedScope = computed(() => memberScope.value === 'suspended')
const currentMemberStatus = computed(() => {
  if (memberScope.value === 'suspended') return 'SUSPENDED'
  if (memberScope.value === 'deleted') return 'DELETED'
  return 'ACTIVE'
})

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

async function loadMembers() {
  loading.value = true
  try {
    members.value = await fetchManagedMembers(keyword.value.trim(), session.accessToken, currentMemberStatus.value)
  } catch (err) {
    if (isAuthError(err)) return
    setError(err)
  } finally {
    loading.value = false
  }
}

async function changeMemberScope(scope) {
  if (memberScope.value === scope) return
  memberScope.value = scope
  members.value = []
  await loadMembers()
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

function isSuspendedMember(member) {
  return member.status === 'SUSPENDED' || member.suspended
}

function getStatusLabel(member) {
  if (member.status === 'DELETED') return '삭제'
  return isSuspendedMember(member) ? '일시정지' : '정상'
}

function getEmptyMessage() {
  if (memberScope.value === 'suspended') return '정지된 회원이 없습니다.'
  if (memberScope.value === 'deleted') return '삭제된 회원이 없습니다.'
  return '회원이 없습니다.'
}

function getDateColumnLabel() {
  if (isSuspendedScope.value) return '정지일'
  if (isDeletedScope.value) return '삭제일'
  return '가입일'
}

function getMemberDateTime(member) {
  if (isSuspendedScope.value) return member.suspendedAt
  if (isDeletedScope.value) return member.deletedAt
  return member.createdAt
}

function getColumnCount() {
  return isSuspendedScope.value || isDeletedScope.value ? 9 : 8
}

function getReasonColumnLabel() {
  if (isDeletedScope.value) return '삭제 사유'
  return '정지 사유'
}

function getMemberReason(member) {
  if (isDeletedScope.value) return member.deleteReason
  return member.suspensionReason
}

function canConfirmSuspension() {
  return !actionLoading.value
    && (!suspensionTarget.value?.suspended || Boolean(suspensionTarget.value.reason?.trim()))
}

function getStatusActionLabel(action) {
  const labels = {
    SUSPEND: '정지',
    RELEASE: '해제',
    DELETE: '삭제',
    RESTORE: '복구'
  }
  return labels[action] || action
}

function askRoleChange(member, role) {
  if (member.role === role) return
  roleTarget.value = { member, role }
}

function cancelRoleChange() {
  roleTarget.value = null
  roleSelectResetKey.value += 1
}

async function confirmRoleChange() {
  if (!roleTarget.value) return

  actionLoading.value = true
  try {
    const updated = await updateManagedMemberRole(
      roleTarget.value.member.id,
      roleTarget.value.role,
      session.accessToken
    )
    members.value = members.value.map(item => item.id === updated.id ? updated : item)
    setNotice(`${updated.name}님의 권한을 변경했습니다.`)
    cancelRoleChange()
  } catch (err) {
    if (isAuthError(err)) return
    setError(err)
  } finally {
    actionLoading.value = false
  }
}

function askSuspensionChange(member) {
  suspensionTarget.value = {
    member,
    suspended: !isSuspendedMember(member),
    reason: ''
  }
}

function cancelSuspensionChange() {
  suspensionTarget.value = null
}

async function confirmSuspensionChange() {
  if (!suspensionTarget.value) return

  actionLoading.value = true
  try {
    const targetName = suspensionTarget.value.member.name
    const updated = await updateManagedMemberSuspension(
      suspensionTarget.value.member.id,
      suspensionTarget.value.suspended,
      session.accessToken,
      suspensionTarget.value.reason
    )
    setNotice(`${targetName}님을 ${isSuspendedMember(updated) ? '일시정지했습니다.' : '정지 해제했습니다.'}`)
    cancelSuspensionChange()
    await loadMembers()
  } catch (err) {
    if (isAuthError(err)) return
    setError(err)
  } finally {
    actionLoading.value = false
  }
}

async function openStatusHistory(member) {
  historyTarget.value = member
  actionLoading.value = true
  try {
    statusHistories.value = await fetchManagedMemberStatusHistories(member.id, session.accessToken)
  } catch (err) {
    historyTarget.value = null
    if (isAuthError(err)) return
    setError(err)
  } finally {
    actionLoading.value = false
  }
}

function closeStatusHistory() {
  historyTarget.value = null
  statusHistories.value = []
}

function askDelete(member) {
  deleteTarget.value = {
    member,
    reason: ''
  }
}

function cancelDelete() {
  deleteTarget.value = null
}

async function confirmDelete() {
  if (!deleteTarget.value) return

  actionLoading.value = true
  try {
    const targetName = deleteTarget.value.member.name
    await deleteManagedMember(
      deleteTarget.value.member.id,
      session.accessToken,
      deleteTarget.value.reason
    )
    setNotice(`${targetName}님을 삭제했습니다.`)
    cancelDelete()
    await loadMembers()
  } catch (err) {
    if (isAuthError(err)) return
    setError(err)
  } finally {
    actionLoading.value = false
  }
}

function askRestore(member) {
  restoreTarget.value = {
    member,
    reason: ''
  }
}

function cancelRestore() {
  restoreTarget.value = null
}

async function confirmRestore() {
  if (!restoreTarget.value) return

  actionLoading.value = true
  try {
    const restored = await restoreManagedMember(
      restoreTarget.value.member.id,
      session.accessToken,
      restoreTarget.value.reason
    )
    setNotice(`${restored.name}님을 복구했습니다.`)
    cancelRestore()
    await loadMembers()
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

function formatDateTime(value) {
  return value ? value.replace('T', ' ').slice(0, 19) : ''
}

onMounted(async () => {
  window.addEventListener('session-updated', syncSession)
  const refreshed = await refreshSessionOnPageLoad()
  if (refreshed) await loadMembers()
})

onUnmounted(() => {
  window.removeEventListener('session-updated', syncSession)
})
</script>

<template>
  <main class="shell">
    <AppHeader
      title="회원 관리"
      :is-logged-in="isLoggedIn"
      :connected-name="connectedName"
      :role-label="roleLabel"
      :is-admin="isAdmin"
    >
      <RouterLink class="button-link secondary" :to="{ name: 'boards' }">게시판</RouterLink>
      <RouterLink class="button-link secondary" :to="{ name: 'popups' }">팝업 관리</RouterLink>
      <button class="ghost" @click="logout">로그아웃</button>
    </AppHeader>
    <NoticeBanner :notice="notice" :error="error" />

    <section class="content">
      <div class="tabs member-scope-tabs" role="tablist" aria-label="회원 관리 범위">
        <button
          type="button"
          role="tab"
          :aria-selected="memberScope === 'active'"
          :class="{ active: memberScope === 'active' }"
          @click="changeMemberScope('active')"
        >
          정상 회원
        </button>
        <button
          type="button"
          role="tab"
          :aria-selected="memberScope === 'suspended'"
          :class="{ active: memberScope === 'suspended' }"
          @click="changeMemberScope('suspended')"
        >
          정지 회원
        </button>
        <button
          type="button"
          role="tab"
          :aria-selected="memberScope === 'deleted'"
          :class="{ active: memberScope === 'deleted' }"
          @click="changeMemberScope('deleted')"
        >
          삭제 회원
        </button>
      </div>
      <div class="toolbar member-toolbar">
        <input v-model="keyword" placeholder="아이디, 이름, 이메일 검색" @keyup.enter="loadMembers" />
        <button :disabled="loading" @click="loadMembers">회원 조회</button>
      </div>

      <section class="table-panel">
        <table class="data-table">
          <thead>
            <tr>
              <th>ID</th>
              <th>아이디</th>
              <th>이름</th>
              <th>이메일</th>
              <th>권한</th>
              <th>상태</th>
              <th>{{ getDateColumnLabel() }}</th>
              <th v-if="isSuspendedScope || isDeletedScope">{{ getReasonColumnLabel() }}</th>
              <th>관리</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="members.length === 0">
              <td :colspan="getColumnCount()" class="table-empty">
                {{ loading ? '조회 중입니다.' : getEmptyMessage() }}
              </td>
            </tr>
            <tr v-for="member in members" :key="member.id">
              <td>{{ member.id }}</td>
              <td>{{ member.loginId }}</td>
              <td>{{ member.name }}</td>
              <td>{{ member.email }}</td>
              <td>
                <select
                  :key="`${member.id}-${member.role}-${roleSelectResetKey}`"
                  :value="member.role"
                  :disabled="isDeletedScope || isSuspendedMember(member) || actionLoading || String(member.id) === currentMemberId"
                  @change="askRoleChange(member, $event.target.value)"
                >
                  <option value="ADMIN">관리자</option>
                  <option value="MANAGER">담당자</option>
                  <option value="USER">사용자</option>
                </select>
              </td>
              <td>
                <span class="state-badge" :class="{ paused: isSuspendedMember(member) || member.status === 'DELETED' }">
                  {{ getStatusLabel(member) }}
                </span>
              </td>
              <td>{{ formatDateTime(getMemberDateTime(member)) }}</td>
              <td v-if="isSuspendedScope || isDeletedScope">{{ getMemberReason(member) || '-' }}</td>
              <td>
                <div v-if="isDeletedScope" class="row">
                  <button
                    class="secondary"
                    :disabled="actionLoading"
                    @click="openStatusHistory(member)"
                  >
                    이력
                  </button>
                  <button
                    class="secondary"
                    :disabled="actionLoading"
                    @click="askRestore(member)"
                  >
                    복구
                  </button>
                </div>
                <div v-else class="row">
                  <button
                    class="secondary"
                    :disabled="actionLoading"
                    @click="openStatusHistory(member)"
                  >
                    이력
                  </button>
                  <button
                    class="ghost"
                    :class="{ danger: !isSuspendedMember(member) }"
                    :disabled="actionLoading || String(member.id) === currentMemberId"
                    @click="askSuspensionChange(member)"
                  >
                    {{ isSuspendedMember(member) ? '해제' : '정지' }}
                  </button>
                  <button
                    class="ghost danger"
                    :disabled="actionLoading || String(member.id) === currentMemberId"
                    @click="askDelete(member)"
                  >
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
      <section class="modal" role="dialog" aria-modal="true" aria-labelledby="member-delete-title">
        <p class="eyebrow">회원 삭제</p>
        <h2 id="member-delete-title">정말 삭제하시겠습니까?</h2>
        <p class="modal-copy">회원은 삭제 상태로 전환되며, 저장된 refresh token도 함께 제거됩니다.</p>
        <div class="delete-target">
          <span>#{{ deleteTarget.member.id }} · {{ deleteTarget.member.loginId }}</span>
          <strong>{{ deleteTarget.member.name }} / {{ deleteTarget.member.email }}</strong>
        </div>
        <textarea
          v-model.trim="deleteTarget.reason"
          maxlength="500"
          placeholder="삭제 사유"
        ></textarea>
        <div class="modal-actions">
          <button class="ghost" type="button" :disabled="actionLoading" @click="cancelDelete">취소</button>
          <button class="danger-button" type="button" :disabled="actionLoading" @click="confirmDelete">삭제</button>
        </div>
      </section>
    </div>

    <div v-if="restoreTarget" class="modal-backdrop" @click.self="cancelRestore">
      <section class="modal" role="dialog" aria-modal="true" aria-labelledby="member-restore-title">
        <p class="eyebrow">회원 복구</p>
        <h2 id="member-restore-title">삭제 회원을 복구하시겠습니까?</h2>
        <p class="modal-copy">복구하면 회원 목록에 다시 표시되며, 해당 회원은 다시 로그인할 수 있습니다.</p>
        <div class="delete-target">
          <span>#{{ restoreTarget.member.id }} · {{ restoreTarget.member.loginId }}</span>
          <strong>{{ restoreTarget.member.name }} / {{ restoreTarget.member.email }}</strong>
        </div>
        <textarea
          v-model.trim="restoreTarget.reason"
          maxlength="500"
          placeholder="복구 사유"
        ></textarea>
        <div class="modal-actions">
          <button class="ghost" type="button" :disabled="actionLoading" @click="cancelRestore">취소</button>
          <button type="button" :disabled="actionLoading" @click="confirmRestore">복구</button>
        </div>
      </section>
    </div>

    <div v-if="roleTarget" class="modal-backdrop" @click.self="cancelRoleChange">
      <section class="modal" role="dialog" aria-modal="true" aria-labelledby="member-role-title">
        <p class="eyebrow">권한 변경</p>
        <h2 id="member-role-title">회원 권한을 변경하시겠습니까?</h2>
        <p class="modal-copy">권한 변경은 다음 로그인 또는 토큰 재발급 이후 화면 권한에 반영될 수 있습니다.</p>
        <div class="delete-target">
          <span>ID: {{ roleTarget.member.loginId }}</span>
          <strong>
            {{ roleTarget.member.name }}:
            {{ getRoleLabel(roleTarget.member.role) }} → {{ getRoleLabel(roleTarget.role) }}
          </strong>
        </div>
        <div class="modal-actions">
          <button class="ghost" type="button" :disabled="actionLoading" @click="cancelRoleChange">취소</button>
          <button type="button" :disabled="actionLoading" @click="confirmRoleChange">변경</button>
        </div>
      </section>
    </div>

    <div v-if="historyTarget" class="modal-backdrop" @click.self="closeStatusHistory">
      <section class="modal history-modal" role="dialog" aria-modal="true" aria-labelledby="member-history-title">
        <p class="eyebrow">삭제/정지 변경 이력</p>
        <h2 id="member-history-title">{{ historyTarget.name }}님 처리 이력</h2>
        <div class="history-list">
          <p v-if="statusHistories.length === 0" class="history-empty">상태 변경 이력이 없습니다.</p>
          <article v-for="history in statusHistories" :key="history.id" class="history-item">
            <div class="history-row">
              <strong>{{ getStatusActionLabel(history.action) }}</strong>
              <span>{{ formatDateTime(history.createdAt) }}</span>
            </div>
            <p>{{ history.reason || '사유 없음' }}</p>
            <span>처리자: {{ history.actorName || '알 수 없는 처리자' }} (#{{ history.actorMemberId }})</span>
          </article>
        </div>
        <div class="modal-actions">
          <button class="ghost" type="button" :disabled="actionLoading" @click="closeStatusHistory">닫기</button>
        </div>
      </section>
    </div>

    <div v-if="suspensionTarget" class="modal-backdrop" @click.self="cancelSuspensionChange">
      <section class="modal" role="dialog" aria-modal="true" aria-labelledby="member-suspension-title">
        <p class="eyebrow">회원 상태 변경</p>
        <h2 id="member-suspension-title">
          {{ suspensionTarget.suspended ? '회원 이용을 일시정지하시겠습니까?' : '회원 정지를 해제하시겠습니까?' }}
        </h2>
        <p class="modal-copy">
          {{ suspensionTarget.suspended
            ? '일시정지하면 해당 회원은 로그인과 토큰 재발급을 할 수 없고, 저장된 refresh token이 제거됩니다.'
            : '정지를 해제하면 해당 회원이 다시 로그인할 수 있습니다.' }}
        </p>
        <div class="delete-target">
          <span>ID: {{ suspensionTarget.member.loginId }}</span>
          <strong>{{ suspensionTarget.member.name }} / {{ suspensionTarget.member.email }}</strong>
        </div>
        <textarea
          v-model.trim="suspensionTarget.reason"
          maxlength="500"
          :placeholder="suspensionTarget.suspended ? '일시정지 사유' : '정지 해제 사유'"
          :required="suspensionTarget.suspended"
        ></textarea>
        <div class="modal-actions">
          <button class="ghost" type="button" :disabled="actionLoading" @click="cancelSuspensionChange">취소</button>
          <button
            type="button"
            :class="{ 'danger-button': suspensionTarget.suspended }"
            :disabled="!canConfirmSuspension()"
            @click="confirmSuspensionChange"
          >
            {{ suspensionTarget.suspended ? '일시정지' : '해제' }}
          </button>
        </div>
      </section>
    </div>
  </main>
</template>
