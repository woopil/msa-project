function getTokenPayload(accessToken) {
  if (!accessToken) return null

  try {
    const payload = accessToken.split('.')[1]
    if (!payload) return null

    const normalizedPayload = payload.replace(/-/g, '+').replace(/_/g, '/')
    const decodedPayload = atob(normalizedPayload)
    const payloadBytes = Uint8Array.from(decodedPayload, char => char.charCodeAt(0))
    return JSON.parse(new TextDecoder().decode(payloadBytes))
  } catch {
    return null
  }
}

function getLoginIdFromToken(accessToken) {
  const decodedPayload = getTokenPayload(accessToken)

  try {
    return decodedPayload.loginId || ''
  } catch {
    return ''
  }
}

function getNameFromToken(accessToken) {
  const decodedPayload = getTokenPayload(accessToken)

  try {
    return decodedPayload.name || ''
  } catch {
    return ''
  }
}

function getMemberIdFromToken(accessToken) {
  const decodedPayload = getTokenPayload(accessToken)

  try {
    return decodedPayload.sub || ''
  } catch {
    return ''
  }
}

function getRoleFromToken(accessToken) {
  const decodedPayload = getTokenPayload(accessToken)

  try {
    return decodedPayload.role || ''
  } catch {
    return ''
  }
}

export function isAccessTokenExpired(accessToken) {
  const payload = getTokenPayload(accessToken)
  if (!payload?.exp) return false

  return payload.exp * 1000 <= Date.now()
}

export function getStoredSession() {
  const accessToken = localStorage.getItem('accessToken') || ''

  return {
    accessToken,
    refreshToken: localStorage.getItem('refreshToken') || '',
    loginId: localStorage.getItem('loginId') || getLoginIdFromToken(accessToken),
    name: getNameFromToken(accessToken) || localStorage.getItem('name') || '',
    memberId: localStorage.getItem('memberId') || getMemberIdFromToken(accessToken),
    role: getRoleFromToken(accessToken) || localStorage.getItem('role') || ''
  }
}

export function saveSession(tokens) {
  if (tokens.accessToken) localStorage.setItem('accessToken', tokens.accessToken)
  if (tokens.refreshToken) localStorage.setItem('refreshToken', tokens.refreshToken)
  const loginId = tokens.loginId || getLoginIdFromToken(tokens.accessToken)
  const name = getNameFromToken(tokens.accessToken) || tokens.name
  const memberId = tokens.memberId || getMemberIdFromToken(tokens.accessToken)
  const role = getRoleFromToken(tokens.accessToken) || tokens.role
  if (loginId) localStorage.setItem('loginId', loginId)
  if (name) localStorage.setItem('name', name)
  if (memberId) localStorage.setItem('memberId', memberId)
  if (role) localStorage.setItem('role', role)
  window.dispatchEvent(new CustomEvent('session-updated', { detail: getStoredSession() }))
}

export function clearSession() {
  localStorage.removeItem('accessToken')
  localStorage.removeItem('refreshToken')
  localStorage.removeItem('loginId')
  localStorage.removeItem('name')
  localStorage.removeItem('memberId')
  localStorage.removeItem('role')
  window.dispatchEvent(new CustomEvent('session-updated', { detail: getStoredSession() }))
}
