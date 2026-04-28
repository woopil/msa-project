export const ROLES = {
  ADMIN: 'ADMIN',
  MANAGER: 'MANAGER',
  USER: 'USER'
}

export function normalizeRole(role) {
  return String(role || '').toUpperCase()
}

export function isAdminRole(role) {
  return normalizeRole(role) === ROLES.ADMIN
}

export function canManagePopups(role) {
  const normalizedRole = normalizeRole(role)
  return normalizedRole === ROLES.ADMIN || normalizedRole === ROLES.MANAGER
}

export function getRoleLabel(role) {
  switch (normalizeRole(role)) {
    case ROLES.ADMIN:
      return '관리자'
    case ROLES.MANAGER:
      return '담당자'
    case ROLES.USER:
      return '사용자'
    default:
      return ''
  }
}
