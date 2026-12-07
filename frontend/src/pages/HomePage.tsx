import { useEffect, useState } from 'react'
import { getHealth, type HealthResponse } from '../api/health'

export default function HomePage() {
  const [health, setHealth] = useState<HealthResponse | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    getHealth().then(setHealth).catch((e: Error) => setError(e.message))
  }, [])

  return (
    <main className="page">
      <h1>LocalReady</h1>
      <p>Yerel Tedarikçi Yeterlilik Platformu</p>
      <section className="card">
        <h2>Backend bağlantısı</h2>
        {error && <p className="status status-down">Bağlanılamadı: {error}</p>}
        {!error && !health && <p className="status">Kontrol ediliyor…</p>}
        {health && (
          <p className="status status-up">
            {health.service}: {health.status} ({health.time})
          </p>
        )}
      </section>
    </main>
  )
}
