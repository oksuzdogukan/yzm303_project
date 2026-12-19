import { getSession, setSession } from '../auth/session'

/**
 * Error from the backend. The backend answers errors as RFC 9457 problem details:
 * { "status": 409, "detail": "Assessment cannot move from DRAFT to QUALIFIED", "fields": {...} }
 */
export class ApiError extends Error {
  readonly status: number
  readonly fields: Record<string, string>

  constructor(status: number, message: string, fields: Record<string, string> = {}) {
    super(message)
    this.status = status
    this.fields = fields
  }
}

// All backend calls go through here, so login headers and error handling live in one place.
async function send(method: string, path: string, body?: unknown): Promise<Response> {
  const headers: Record<string, string> = { ...getSession()?.headers }
  const isForm = body instanceof FormData // file upload: the browser sets the content type itself
  if (body !== undefined && !isForm) headers['Content-Type'] = 'application/json'

  const response = await fetch(`/api${path}`, {
    method,
    headers,
    body: body === undefined || isForm ? body : JSON.stringify(body),
  })

  // The JWT expired or is no longer valid: forget it, so the app shows the login links again.
  if (response.status === 401 && getSession()?.headers.Authorization) {
    setSession(null)
  }

  if (!response.ok) {
    let detail = `${method} /api${path} failed: ${response.status}`
    let fields: Record<string, string> = {}
    try {
      const problem = await response.json()
      detail = problem.detail ?? detail
      fields = problem.fields ?? {}
    } catch {
      // body was not JSON; keep the generic message
    }
    throw new ApiError(response.status, detail, fields)
  }
  return response
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const response = await send(method, path, body)
  return response.status === 204 ? (undefined as T) : ((await response.json()) as T)
}

export function apiDelete(path: string): Promise<void> {
  return request<void>('DELETE', path)
}

export function apiGet<T>(path: string): Promise<T> {
  return request<T>('GET', path)
}

export async function apiGetFile(path: string): Promise<Blob> {
  return (await send('GET', path)).blob()
}

/** `body` is sent as JSON, or as multipart form data if it is a FormData. */
export function apiPost<T>(path: string, body?: unknown): Promise<T> {
  return request<T>('POST', path, body)
}

export function apiPut<T>(path: string, body: unknown): Promise<T> {
  return request<T>('PUT', path, body)
}
