import { apiGet, apiPost } from './client'

export interface Notification {
  id: number
  subject: string
  body: string
  link: string | null // page in this app, e.g. "/assessments/5"
  createdAt: string
  read: boolean
}

/** The logged-in user's newest 50, newest first. */
export const listNotifications = () => apiGet<Notification[]>('/notifications')

export const markNotificationRead = (id: number) => apiPost<void>(`/notifications/${id}/read`)
