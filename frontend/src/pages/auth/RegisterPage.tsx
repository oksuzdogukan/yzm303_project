import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { register, type RegisterForm } from '../../api/auth'
import { setSession } from '../../auth/session'
import ErrorMessage from '../../components/ErrorMessage'
import PrivacyNotice from '../../components/PrivacyNotice'

const emptyForm: RegisterForm = { email: '', password: '', fullName: '', role: 'SUPPLIER', organizationName: '' }

/**
 * A supplier or a buyer signs up and creates their company (FR-01).
 * Rules are checked again on the server (NFR-02); the browser checks are only for convenience.
 */
export default function RegisterPage() {
  const navigate = useNavigate()
  const [form, setForm] = useState<RegisterForm>(emptyForm)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<unknown>(null)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      setSession(await register(form))
      navigate('/')
    } catch (e) {
      setError(e)
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="card auth-card">
      <h1>Register your company</h1>
      <ErrorMessage error={error} />
      <form className="stack" onSubmit={submit}>
        <fieldset>
          <legend>I am a</legend>
          <label className="check">
            <input
              type="radio"
              name="role"
              checked={form.role === 'SUPPLIER'}
              onChange={() => setForm({ ...form, role: 'SUPPLIER' })}
            />
            Supplier (I want to qualify)
          </label>
          <label className="check">
            <input
              type="radio"
              name="role"
              checked={form.role === 'BUYER'}
              onChange={() => setForm({ ...form, role: 'BUYER' })}
            />
            Buyer (I review suppliers)
          </label>
        </fieldset>
        <label>
          Company name
          <input
            required
            maxLength={200}
            value={form.organizationName}
            onChange={(e) => setForm({ ...form, organizationName: e.target.value })}
          />
        </label>
        <label>
          Your full name
          <input
            required
            maxLength={150}
            autoComplete="name"
            value={form.fullName}
            onChange={(e) => setForm({ ...form, fullName: e.target.value })}
          />
        </label>
        <label>
          E-mail
          <input
            type="email"
            required
            maxLength={255}
            autoComplete="email"
            value={form.email}
            onChange={(e) => setForm({ ...form, email: e.target.value })}
          />
        </label>
        <label>
          Password (at least 15 characters)
          <input
            type="password"
            required
            minLength={15}
            maxLength={72}
            autoComplete="new-password"
            value={form.password}
            onChange={(e) => setForm({ ...form, password: e.target.value })}
          />
        </label>
        <PrivacyNotice />
        <button type="submit" disabled={busy}>
          {busy ? 'Creating account…' : 'Create account'}
        </button>
      </form>
      <p className="muted">
        Already registered? <Link to="/login">Log in</Link>
      </p>
    </section>
  )
}
