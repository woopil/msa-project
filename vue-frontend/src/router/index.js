import { createRouter, createWebHistory } from 'vue-router'
import { canManagePopups, isAdminRole } from '@/api/roleUtils'
import { clearSession, getStoredSession, isAccessTokenExpired } from '@/api/sessionStorage'
import BoardPage from '@/pages/BoardPage.vue'
import LoginPage from '@/pages/LoginPage.vue'
import MembersPage from '@/pages/MembersPage.vue'
import NotFoundPage from '@/pages/NotFoundPage.vue'
import PopupManagementPage from '@/pages/PopupManagementPage.vue'

const routes = [
  {
    path: '/',
    redirect: () => (getStoredSession().accessToken ? { name: 'boards' } : { name: 'login' })
  },
  {
    path: '/login',
    name: 'login',
    component: LoginPage,
    meta: { guestOnly: true }
  },
  {
    path: '/boards',
    name: 'boards',
    component: BoardPage,
    meta: { requiresAuth: true }
  },
  {
    path: '/members',
    name: 'members',
    component: MembersPage,
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/popups',
    name: 'popups',
    component: PopupManagementPage,
    meta: { requiresAuth: true, requiresPopupManager: true }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: NotFoundPage
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const session = getStoredSession()
  const hasAccessToken = Boolean(session.accessToken)
  const hasExpiredToken = hasAccessToken && isAccessTokenExpired(session.accessToken)
  const canRefreshToken = Boolean(session.refreshToken)

  if (hasExpiredToken && !canRefreshToken) {
    clearSession()

    if (to.name !== 'login') {
      return { name: 'login', query: { expired: '1' } }
    }

    return true
  }

  if (to.meta.requiresAuth && !hasAccessToken) {
    return { name: 'login' }
  }

  if (to.meta.requiresAdmin && !isAdminRole(session.role)) {
    return { name: 'boards' }
  }

  if (to.meta.requiresPopupManager && !canManagePopups(session.role)) {
    return { name: 'boards' }
  }

  if (to.meta.guestOnly && hasAccessToken) {
    return { name: 'boards' }
  }

  return true
})

export default router
