import { apiRequest, authHeaders } from '@/api/httpClient'

export function fetchActivePopups(accessToken, audience = 'ALL') {
  const params = new URLSearchParams({ audience })

  return apiRequest(`/popups/active?${params}`, {
    headers: authHeaders(accessToken),
    skipAuthRefresh: true
  })
}

export function fetchManagedPopups(accessToken) {
  return apiRequest('/popups/admin', {
    headers: authHeaders(accessToken)
  })
}

export function createManagedPopup(popupForm, accessToken) {
  return apiRequest('/popups/admin', {
    method: 'POST',
    headers: authHeaders(accessToken),
    body: JSON.stringify(popupForm)
  })
}

export function updateManagedPopup(id, popupForm, accessToken) {
  return apiRequest(`/popups/admin/${id}`, {
    method: 'PUT',
    headers: authHeaders(accessToken),
    body: JSON.stringify(popupForm)
  })
}

export function deleteManagedPopup(id, accessToken) {
  return apiRequest(`/popups/admin/${id}`, {
    method: 'DELETE',
    headers: authHeaders(accessToken)
  })
}
