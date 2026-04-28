import { clearSession, getStoredSession, saveSession } from '@/api/sessionStorage'

const API_BASE_URL = '/api'
let unauthorizedHandler = null
let refreshPromise = null

export class ApiError extends Error {
  constructor(message, status, body) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.body = body
  }
}

export function isAuthError(err) {
  return err instanceof ApiError && (err.status === 401 || err.status === 403)
}

export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = handler
}

export function authHeaders(accessToken) {
  return accessToken ? { Authorization: `Bearer ${accessToken}` } : {}
}

function withJsonHeaders(options) {
  return {
    ...options,
    headers: {
      ...(options.body ? { 'Content-Type': 'application/json' } : {}),
      ...(options.headers || {})
    }
  }
}

async function parseResponseBody(response) {
  const contentType = response.headers.get('content-type') || ''
  return contentType.includes('application/json')
    ? await response.json()
    : await response.text()
}

function createApiError(response, body) {
  const message = typeof body === 'object'
    ? body.message || body.code || '요청에 실패했습니다.'
    : body || '요청에 실패했습니다.'

  return new ApiError(message, response.status, body)
}

async function refreshSession() {
  const { refreshToken, loginId, name } = getStoredSession()
  if (!refreshToken) return null

  if (!refreshPromise) {
    refreshPromise = fetch(`${API_BASE_URL}/members/refresh`, withJsonHeaders({
      method: 'POST',
      body: JSON.stringify({ refreshToken })
    }))
      .then(async (response) => {
        const body = await parseResponseBody(response)

        if (!response.ok) {
          throw createApiError(response, body)
        }

        const nextSession = { ...body, loginId: body.loginId || loginId, name: body.name || name }
        saveSession(nextSession)
        return nextSession
      })
      .finally(() => {
        refreshPromise = null
      })
  }

  return refreshPromise
}

function buildRetryOptions(options, accessToken) {
  return {
    ...options,
    headers: {
      ...(options.headers || {}),
      ...authHeaders(accessToken)
    },
    skipAuthRefresh: true
  }
}

export async function apiRequest(path, options = {}) {
  const response = await fetch(`${API_BASE_URL}${path}`, withJsonHeaders(options))

  const body = await parseResponseBody(response)

  if (!response.ok) {
    const error = createApiError(response, body)

    if (isAuthError(error) && !options.skipAuthRefresh) {
      try {
        const refreshedSession = await refreshSession()

        if (refreshedSession?.accessToken) {
          return apiRequest(path, buildRetryOptions(options, refreshedSession.accessToken))
        }
      } catch {
        clearSession()
      }
    }

    if (isAuthError(error) && unauthorizedHandler) {
      unauthorizedHandler(error)
    }

    throw error
  }

  return body
}
