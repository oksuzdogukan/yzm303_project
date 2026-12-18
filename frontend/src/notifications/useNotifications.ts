import { useState } from 'react'
import { useLocation, useOutletContext } from 'react-router'
import { listNotifications, type Notification } from '../api/notifications'
import { useSession } from '../auth/session'
import { useLoad } from '../useLoad'

export interface NotificationState {
  items: Notification[] | null // null = not loaded
  unread: number
  error: unknown
  refresh: () => void
}

/**
 * Loads the notifications once for the whole app: Layout shows the unread count and hands the
 * same list to the pages, so the two can never disagree. Loads again on every page change.
 */
export function useNotifications(): NotificationState {
  const user = useSession()?.label ?? null
  const location = useLocation()
  const [version, setVersion] = useState(0)
  const { data, error } = useLoad(
    async () => ({ user, items: user ? await listNotifications() : [] }),
    `${user}|${location.key}|${version}`,
  )

  // useLoad keeps the old data while loading; never show it to the next user.
  const items = data && data.user === user ? data.items : null
  return {
    items,
    unread: items?.filter((n) => !n.read).length ?? 0,
    error,
    refresh: () => setVersion((v) => v + 1),
  }
}

/** For pages inside Layout. */
export const useSharedNotifications = () => useOutletContext<NotificationState>()
