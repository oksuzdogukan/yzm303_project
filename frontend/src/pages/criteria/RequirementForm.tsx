import { useState, type FormEvent } from 'react'
import type { Requirement, RequirementInput, RuleType } from '../../api/criteria'
import type { DocumentType } from '../../api/documents'
import ErrorMessage from '../../components/ErrorMessage'
import { ruleTypeLabel } from '../../labels'

const ruleTypes = Object.keys(ruleTypeLabel) as RuleType[]

/** Parameters a new requirement of each rule type starts with (same names as the backend Creators). */
const defaultParams: Record<RuleType, Record<string, unknown>> = {
  DOCUMENT_VALID: { documentTypes: [], minRemainingDays: 30 },
  MIN_EXPERIENCE_YEARS: { years: 5 },
  MANUAL_CHECK: { guidance: '' },
}

function emptyInput(): RequirementInput {
  return { name: '', description: '', ruleType: 'DOCUMENT_VALID', params: defaultParams.DOCUMENT_VALID, mandatory: true, weight: 1 }
}

function inputOf(requirement: Requirement): RequirementInput {
  const { name, description, ruleType, params, mandatory, weight } = requirement
  return { name, description: description ?? '', ruleType, params, mandatory, weight }
}

interface Props {
  /** Absent: add a new requirement. */
  editing?: Requirement
  /** null while loading, or if loading failed. */
  documentTypes: DocumentType[] | null
  documentTypesError: unknown
  /** A change is being sent: this form may not send another one. */
  busy: boolean
  onSave: (input: RequirementInput) => Promise<void>
  onCancel?: () => void
}

/** Adds or edits one requirement of a draft version. The backend checks the parameters again. */
export default function RequirementForm(props: Props) {
  const { editing, documentTypes, documentTypesError, busy, onSave, onCancel } = props
  const [form, setForm] = useState<RequirementInput>(editing ? inputOf(editing) : emptyInput())
  const [error, setError] = useState<unknown>(null)

  const setParam = (key: string, value: unknown) => setForm({ ...form, params: { ...form.params, [key]: value } })
  const chooseRuleType = (ruleType: RuleType) => setForm({ ...form, ruleType, params: defaultParams[ruleType] })

  async function submit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    try {
      await onSave(form)
    } catch (e) {
      setError(e)
    }
  }

  return (
    <form className="stack" onSubmit={submit}>
      <ErrorMessage error={error} />
      <label>
        Name
        <input required maxLength={200} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
      </label>
      <label>
        Description (optional)
        <input value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
      </label>
      <label>
        Rule
        <select value={form.ruleType} onChange={(e) => chooseRuleType(e.target.value as RuleType)}>
          {ruleTypes.map((type) => (
            <option key={type} value={type}>
              {ruleTypeLabel[type]}
            </option>
          ))}
        </select>
      </label>

      {form.ruleType === 'DOCUMENT_VALID' && (
        <DocumentParams
          selected={(form.params.documentTypes as string[] | undefined) ?? []}
          minRemainingDays={form.params.minRemainingDays as number | ''}
          documentTypes={documentTypes}
          documentTypesError={documentTypesError}
          setParam={setParam}
        />
      )}
      {form.ruleType === 'MIN_EXPERIENCE_YEARS' && (
        <label>
          At least this many years of experience
          <input
            type="number"
            required
            min={0}
            value={form.params.years as number | ''}
            onChange={(e) => setParam('years', e.target.value === '' ? '' : Number(e.target.value))}
          />
        </label>
      )}
      {form.ruleType === 'MANUAL_CHECK' && (
        <label>
          What the reviewer checks
          <textarea
            required
            rows={2}
            value={form.params.guidance as string}
            onChange={(e) => setParam('guidance', e.target.value)}
          />
        </label>
      )}

      <label className="check">
        <input type="checkbox" checked={form.mandatory} onChange={(e) => setForm({ ...form, mandatory: e.target.checked })} />
        Mandatory (if it is not met, the supplier is not qualified)
      </label>
      <label>
        Weight in the comparison score (0–10)
        <input
          type="number"
          required
          min={0}
          max={10}
          value={form.weight}
          onChange={(e) => setForm({ ...form, weight: Number(e.target.value) })}
        />
      </label>
      <div className="inline-form">
        <button type="submit" disabled={busy}>
          {editing ? 'Save requirement' : 'Add requirement'}
        </button>
        {onCancel && (
          <button type="button" className="secondary" disabled={busy} onClick={onCancel}>
            Cancel
          </button>
        )}
      </div>
    </form>
  )
}

interface DocumentParamsProps {
  selected: string[]
  minRemainingDays: number | ''
  documentTypes: DocumentType[] | null
  documentTypesError: unknown
  setParam: (key: string, value: unknown) => void
}

/** Any one of the chosen document types meets the requirement, if it is valid long enough. */
function DocumentParams(props: DocumentParamsProps) {
  const { selected, minRemainingDays, documentTypes, documentTypesError, setParam } = props

  function toggle(code: string, on: boolean) {
    setParam('documentTypes', on ? [...selected, code] : selected.filter((c) => c !== code))
  }

  return (
    <>
      <fieldset>
        <legend>Accepted documents (any one of them)</legend>
        <ErrorMessage error={documentTypesError} />
        {!documentTypes && !documentTypesError && <p className="muted">Loading document types…</p>}
        {documentTypes?.map((type) => (
          <label key={type.code} className="check">
            <input type="checkbox" checked={selected.includes(type.code)} onChange={(e) => toggle(type.code, e.target.checked)} />
            {type.name}
          </label>
        ))}
      </fieldset>
      <label>
        Days the document must still be valid
        <input
          type="number"
          required
          min={0}
          value={minRemainingDays}
          onChange={(e) => setParam('minRemainingDays', e.target.value === '' ? '' : Number(e.target.value))}
        />
      </label>
    </>
  )
}
