import { apiRequest, authHeaders } from '@/api/httpClient'

function buildBoardSearchParams(filters) {
  const params = new URLSearchParams({
    page: String(filters.page),
    size: String(filters.size),
    sortBy: filters.sortBy,
    direction: filters.direction
  })

  if (filters.keyword?.trim()) params.set('keyword', filters.keyword.trim())

  return params
}

export function fetchBoards(filters, accessToken) {
  return apiRequest(`/boards?${buildBoardSearchParams(filters)}`, {
    headers: authHeaders(accessToken)
  })
}

export function fetchMyBoards(filters, accessToken) {
  return apiRequest(`/boards/me?${buildBoardSearchParams(filters)}`, {
    headers: authHeaders(accessToken)
  })
}

export function createBoardPost(boardForm, accessToken) {
  return apiRequest('/boards', {
    method: 'POST',
    headers: authHeaders(accessToken),
    body: JSON.stringify(boardForm)
  })
}

export function updateBoardPost(id, boardForm, accessToken) {
  return apiRequest(`/boards/${id}`, {
    method: 'PUT',
    headers: authHeaders(accessToken),
    body: JSON.stringify(boardForm)
  })
}

export function deleteBoardPost(id, accessToken) {
  return apiRequest(`/boards/${id}`, {
    method: 'DELETE',
    headers: authHeaders(accessToken)
  })
}
