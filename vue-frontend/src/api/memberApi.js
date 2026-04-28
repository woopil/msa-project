import { apiRequest, authHeaders } from '@/api/httpClient'

export function signupMember(signupForm) {
  return apiRequest('/members/signup', {
    method: 'POST',
    body: JSON.stringify(signupForm)
  })
}

export function loginMember(loginForm) {
  return apiRequest('/members/login', {
    method: 'POST',
    body: JSON.stringify(loginForm),
    skipAuthRefresh: true
  })
}

export function refreshMemberToken(refreshToken) {
  return apiRequest('/members/refresh', {
    method: 'POST',
    body: JSON.stringify({ refreshToken }),
    skipAuthRefresh: true
  })
}

export function logoutMember(accessToken) {
  return apiRequest('/members/logout', {
    method: 'POST',
    headers: authHeaders(accessToken)
  })
}

export function fetchManagedMembers(keyword, accessToken, status = 'ACTIVE') {
  const params = new URLSearchParams()
  if (keyword) params.set('keyword', keyword)
  if (status) params.set('status', status)
  if (status === 'DELETED') params.set('deleted', 'true')

  const query = params.toString()
  return apiRequest(`/members/admin${query ? `?${query}` : ''}`, {
    headers: authHeaders(accessToken)
  })
}

export function updateManagedMemberRole(id, role, accessToken) {
  return apiRequest(`/members/admin/${id}/role`, {
    method: 'PATCH',
    headers: authHeaders(accessToken),
    body: JSON.stringify({ role })
  })
}

export function updateManagedMemberSuspension(id, suspended, accessToken, reason = '') {
  return apiRequest(`/members/admin/${id}/suspension`, {
    method: 'PATCH',
    headers: authHeaders(accessToken),
    body: JSON.stringify({ suspended, reason })
  })
}

export function fetchManagedMemberStatusHistories(id, accessToken) {
  return apiRequest(`/members/admin/${id}/status-history`, {
    headers: authHeaders(accessToken)
  })
}

export function deleteManagedMember(id, accessToken, reason = '') {
  return apiRequest(`/members/admin/${id}`, {
    method: 'DELETE',
    headers: authHeaders(accessToken),
    body: JSON.stringify({ reason })
  })
}

export function restoreManagedMember(id, accessToken, reason = '') {
  return apiRequest(`/members/admin/${id}/restore`, {
    method: 'PATCH',
    headers: authHeaders(accessToken),
    body: JSON.stringify({ reason })
  })
}
