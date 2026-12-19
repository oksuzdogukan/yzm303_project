import { useState, type FormEvent } from 'react'
import { getCompanyProfile, updateCompanyProfile, type CompanyProfile, type CompanyProfileInput } from '../../api/organization'
import { useSession } from '../../auth/session'
import ErrorMessage from '../../components/ErrorMessage'
import { useLoad } from '../../useLoad'

const thisYear = new Date().getFullYear()

/** The profile of my company. For a supplier, the founding year gives the years of experience. */
export default function CompanyProfilePage() {
  const session = useSession()
  const { data: profile, error, loading, setData } = useLoad(getCompanyProfile, `${session?.label}`)
  const canEdit = session?.role === 'SUPPLIER' || session?.role === 'BUYER'

  return (
    <>
      <h1>My company</h1>
      <ErrorMessage error={error} />
      {loading && <p className="muted">Loading…</p>}
      {profile && (canEdit ? <ProfileForm profile={profile} onSaved={setData} /> : <ProfileView profile={profile} />)}
    </>
  )
}

function ProfileView({ profile }: { profile: CompanyProfile }) {
  return (
    <section className="card">
      <p><strong>{profile.name}</strong></p>
      <p>Sector: {profile.sector ?? '—'} · City: {profile.city ?? '—'}</p>
      <p>Founded: {profile.foundedYear ?? '—'} · Employees: {profile.employeeCount ?? '—'}</p>
    </section>
  )
}

function ProfileForm({ profile, onSaved }: { profile: CompanyProfile; onSaved: (p: CompanyProfile) => void }) {
  const [form, setForm] = useState<CompanyProfileInput>({
    name: profile.name,
    sector: profile.sector,
    city: profile.city,
    foundedYear: profile.foundedYear,
    employeeCount: profile.employeeCount,
  })
  const [busy, setBusy] = useState(false)
  const [formError, setFormError] = useState<unknown>(null)
  const [saved, setSaved] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setFormError(null)
    setSaved(false)
    try {
      onSaved(await updateCompanyProfile(form))
      setSaved(true)
    } catch (e) {
      setFormError(e)
    } finally {
      setBusy(false)
    }
  }

  const number = (value: string) => (value === '' ? null : Number(value))

  return (
    <section className="card">
      {profile.type === 'SUPPLIER' && (
        <p className="muted">
          Buyers' criteria may ask for a minimum number of years of experience. LocalReady counts them from the
          founding year.
        </p>
      )}
      {saved && <div className="alert alert-good">Profile saved.</div>}
      <ErrorMessage error={formError} />
      <form className="stack" onSubmit={submit}>
        <label>
          Company name
          <input required maxLength={200} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
        </label>
        <label>
          Sector
          <input maxLength={100} value={form.sector ?? ''} onChange={(e) => setForm({ ...form, sector: e.target.value })} />
        </label>
        <label>
          City
          <input maxLength={100} value={form.city ?? ''} onChange={(e) => setForm({ ...form, city: e.target.value })} />
        </label>
        <label>
          Founding year
          <input
            type="number"
            min={1800}
            max={thisYear}
            value={form.foundedYear ?? ''}
            onChange={(e) => setForm({ ...form, foundedYear: number(e.target.value) })}
          />
        </label>
        <label>
          Number of employees
          <input
            type="number"
            min={0}
            value={form.employeeCount ?? ''}
            onChange={(e) => setForm({ ...form, employeeCount: number(e.target.value) })}
          />
        </label>
        <button type="submit" disabled={busy}>
          Save profile
        </button>
      </form>
    </section>
  )
}
