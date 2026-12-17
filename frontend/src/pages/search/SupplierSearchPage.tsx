import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router'
import type { AssessmentStatus } from '../../api/assessments'
import { searchSuppliers, type SearchForm, type SupplierMatch } from '../../api/search'
import { listOwnCriteriaSets } from '../../api/criteria'
import { useSession } from '../../auth/session'
import { useLoad } from '../../useLoad'
import ErrorMessage from '../../components/ErrorMessage'
import { AssessmentBadge } from '../../components/StatusBadge'
import { assessmentStatusLabel } from '../../labels'

// Common document type codes (same codes as the document module and the criteria parameters).
const DOCUMENT_TYPES = ['ISO_9001', 'ISO_14001', 'ISO_45001', 'OHSAS_18001']
const STATUSES: AssessmentStatus[] = ['QUALIFIED', 'IN_REVIEW', 'SUSPENDED', 'NOT_QUALIFIED']
const MAX_COMPARE = 5

const emptyForm: SearchForm = { name: '', sector: '', city: '', documentTypes: [], statuses: [] }

/** Buyer searches suppliers (FR-12) and picks 2-5 of them to compare. */
export default function SupplierSearchPage() {
  const navigate = useNavigate()
  const [form, setForm] = useState<SearchForm>(emptyForm)
  const [results, setResults] = useState<SupplierMatch[] | null>(null)
  const [selected, setSelected] = useState<number[]>([])
  const [versionId, setVersionId] = useState('')
  const [error, setError] = useState<unknown>(null)

  async function search(event: FormEvent) {
    event.preventDefault()
    setError(null)
    try {
      setResults(await searchSuppliers(form))
      setSelected([])
    } catch (e) {
      setError(e)
    }
  }

  function toggle<T>(list: T[], value: T): T[] {
    return list.includes(value) ? list.filter((v) => v !== value) : [...list, value]
  }

  const canCompare = selected.length >= 2 && selected.length <= MAX_COMPARE && Number(versionId) > 0

  return (
    <>
      <h1>Find suppliers</h1>
      <form className="card search-form" onSubmit={search}>
        <div className="grid">
          <label>
            Company name
            <input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          </label>
          <label>
            Sector
            <input value={form.sector} onChange={(e) => setForm({ ...form, sector: e.target.value })} />
          </label>
          <label>
            City
            <input value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} />
          </label>
        </div>
        <fieldset>
          <legend>Holds a valid document (all of)</legend>
          {DOCUMENT_TYPES.map((type) => (
            <label key={type} className="check">
              <input
                type="checkbox"
                checked={form.documentTypes.includes(type)}
                onChange={() => setForm({ ...form, documentTypes: toggle(form.documentTypes, type) })}
              />
              {type}
            </label>
          ))}
        </fieldset>
        <fieldset>
          <legend>Status at our company (any of)</legend>
          {STATUSES.map((status) => (
            <label key={status} className="check">
              <input
                type="checkbox"
                checked={form.statuses.includes(status)}
                onChange={() => setForm({ ...form, statuses: toggle(form.statuses, status) })}
              />
              {assessmentStatusLabel[status]}
            </label>
          ))}
        </fieldset>
        <div className="button-row">
          <button type="submit">Search</button>
          <button type="button" className="secondary" onClick={() => setForm(emptyForm)}>
            Clear
          </button>
        </div>
      </form>

      <ErrorMessage error={error} />

      {results && (
        <>
          <h2>{results.length} {results.length === 1 ? 'supplier' : 'suppliers'}</h2>
          {results.length > 0 && (
            <table className="table">
              <thead>
                <tr>
                  <th>Select</th>
                  <th>Company</th>
                  <th>Sector</th>
                  <th>City</th>
                  <th>Status at our company</th>
                </tr>
              </thead>
              <tbody>
                {results.map((s) => (
                  <tr key={s.supplierId}>
                    <td>
                      <input
                        type="checkbox"
                        aria-label={`Add ${s.name} to comparison`}
                        checked={selected.includes(s.supplierId)}
                        disabled={!selected.includes(s.supplierId) && selected.length >= MAX_COMPARE}
                        onChange={() => setSelected(toggle(selected, s.supplierId))}
                      />
                    </td>
                    <td>{s.name}</td>
                    <td>{s.sector ?? '—'}</td>
                    <td>{s.city ?? '—'}</td>
                    <td>{s.statusForBuyer ? <AssessmentBadge status={s.statusForBuyer} /> : <span className="muted">No application</span>}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          <div className="card inline-form">
            <CompareVersionField value={versionId} onChange={setVersionId} />
            <button
              disabled={!canCompare}
              onClick={() => navigate(`/suppliers/compare?version=${versionId}&ids=${selected.join(',')}`)}
            >
              Compare {selected.length} selected
            </button>
            <span className="muted">Select 2–{MAX_COMPARE} suppliers.</span>
          </div>
        </>
      )}
    </>
  )
}

/**
 * Buyers pick one of their own published criteria sets. Reviewers and admins cannot list
 * criteria sets yet (the criteria API is buyer only), so they type the version id.
 */
function CompareVersionField({ value, onChange }: { value: string; onChange: (versionId: string) => void }) {
  const session = useSession()
  const isBuyer = session?.role === 'BUYER'
  const ownSets = useLoad(() => (isBuyer ? listOwnCriteriaSets() : Promise.resolve([])), session?.label ?? '')
  const published = ownSets.data?.filter((set) => set.latestPublishedVersionId !== null) ?? []

  if (!isBuyer) {
    return (
      <label>
        Criteria version id to compare against
        <input type="number" min={1} value={value} onChange={(e) => onChange(e.target.value)} />
      </label>
    )
  }
  return (
    <label>
      Criteria set to compare against
      <select value={value} onChange={(e) => onChange(e.target.value)}>
        <option value="">{ownSets.loading ? 'Loading…' : 'Choose a criteria set'}</option>
        {published.map((set) => (
          <option key={set.id} value={set.latestPublishedVersionId ?? ''}>
            {set.name}
            {set.archived ? ' (archived)' : ''}
          </option>
        ))}
      </select>
      <ErrorMessage error={ownSets.error} />
    </label>
  )
}
