import { useSyncExternalStore } from 'react'

export type Role = 'SUPPLIER' | 'BUYER' | 'REVIEWER' | 'ADMIN'

/**
 * Who is logged in, and which headers prove it to the backend.
 * - Dev mode: headers = { 'X-Dev-User': 'SUPPLIER:1:10' } (backend "dev" profile only)
 * - Real login (auth module): headers = { Authorization: 'Bearer <jwt>' }
 * The rest of the app only reads `role` and never cares which kind it is.
 */
export interface Session {
  label: string
  role: Role
  headers: Record<string, string>
}

const STORAGE_KEY = 'localready.session'
const listeners = new Set<() => void>()
let current: Session | null = load()

function load(): Session | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    return raw ? (JSON.parse(raw) as Session) : null
  } catch {
    return null
  }
}

export function getSession(): Session | null {
  return current
}

/** Call with the new session after login, or null on logout. */
export function setSession(session: Session | null): void {
  current = session
  try {
    if (session) localStorage.setItem(STORAGE_KEY, JSON.stringify(session))
    else localStorage.removeItem(STORAGE_KEY)
  } catch {
    // storage blocked (private window): the session just lives until reload
  }
  listeners.forEach((listener) => listener())
}

function subscribe(listener: () => void): () => void {
  listeners.add(listener)
  return () => listeners.delete(listener)
}

/** React hook: re-renders the component when the user logs in, out, or switches. */
export function useSession(): Session | null {
  return useSyncExternalStore(subscribe, getSession)
}
