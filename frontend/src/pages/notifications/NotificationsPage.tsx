import { useState } from 'react'
import { useNavigate } from 'react-router'
import { markNotificationRead, type Notification } from '../../api/notifications'
import ErrorMessage from '../../components/ErrorMessage'
import { formatDateTime } from '../../labels'
import { useSharedNotifications } from '../../notifications/useNotifications'

/** The user's own notifications. Opening one marks it as read. */
export default function NotificationsPage() {
  const { items, error, refresh } = useSharedNotifications()
  const navigate = useNavigate()
  const [actionError, setActionError] = useState<unknown>(null)

  async function markRead(notification: Notification) {
    setActionError(null)
    try {
      await markNotificationRead(notification.id)
      refresh()
    } catch (e) {
      setActionError(e)
    }
  }

  async function open(notification: Notification, link: string) {
    if (!notification.read) {
      // Opening the page matters more than the mark: if this fails, it just stays unread.
      await markNotificationRead(notification.id).catch(() => undefined)
    }
    navigate(link)
  }

  return (
    <>
      <h1>Notifications</h1>
      <ErrorMessage error={error ?? actionError} />
      {!items && !error && <p>Loading…</p>}
      {items && items.length === 0 && <p className="muted">No notifications yet.</p>}
      {items?.map((n) => (
        <article key={n.id} className={n.read ? 'card' : 'card notification-unread'}>
          <div className="title-row">
            <strong>{n.subject}</strong>
            {!n.read && <span className="badge badge-info">New</span>}
            <span className="muted">{formatDateTime(n.createdAt)}</span>
          </div>
          <p className="notification-body">{n.body}</p>
          <div className="button-row">
            {n.link && (
              <button className="small" onClick={() => open(n, n.link!)}>
                Open application
              </button>
            )}
            {!n.read && (
              <button className="secondary small" onClick={() => markRead(n)}>
                Mark as read
              </button>
            )}
          </div>
        </article>
      ))}
    </>
  )
}
