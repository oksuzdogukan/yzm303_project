import { useState } from 'react'
import { Link, useParams } from 'react-router'
import {
  addRequirement,
  archiveCriteriaSet,
  createDraft,
  getCriteriaSet,
  getVersion,
  listVersions,
  publishVersion,
  removeRequirement,
  replaceRequirement,
  type CriteriaVersionSummary,
  type Requirement,
} from '../../api/criteria'
import { listDocumentTypes, type DocumentType } from '../../api/documents'
import { useSession } from '../../auth/session'
import ErrorMessage from '../../components/ErrorMessage'
import { formatDateTime, ruleTypeLabel, versionStatusLabel } from '../../labels'
import { useLoad } from '../../useLoad'
import RequirementForm from './RequirementForm'

/**
 * One criteria set: its versions and the requirements of the chosen version.
 * Only a draft can change. Publishing freezes it; a new draft copies the latest published version.
 */
export default function CriteriaSetPage() {
  const setId = Number(useParams().setId)
  const session = useSession()
  const [reload, setReload] = useState(0)
  const key = `${session?.label}:${setId}:${reload}`
  const set = useLoad(() => getCriteriaSet(setId), key)
  const versions = useLoad(() => listVersions(setId), key)
  const types = useLoad(listDocumentTypes, session?.label ?? '')
  const [chosenId, setChosenId] = useState<number | null>(null)
  const [busy, setBusy] = useState(false)
  const [actionError, setActionError] = useState<unknown>(null)

  const list = versions.data ?? []
  const current = list.find((v) => v.id === chosenId) ?? defaultVersion(list)
  const hasDraft = list.some((v) => v.status === 'DRAFT')
  const archived = set.data?.archived ?? false
  const locked = busy || versions.loading

  /** Sends one change and reloads the set. Until then every button that changes something is off. */
  async function change(action: () => Promise<unknown>) {
    setBusy(true)
    try {
      await action()
      setReload((n) => n + 1)
    } finally {
      setBusy(false)
    }
  }

  async function run(action: () => Promise<void>, question?: string) {
    if (question && !window.confirm(question)) return
    setActionError(null)
    try {
      await change(action)
    } catch (e) {
      setActionError(e)
    }
  }

  const newDraft = () => run(async () => setChosenId((await createDraft(setId)).id))
  const publish = (version: CriteriaVersionSummary) =>
    run(
      () => publishVersion(setId, version.id),
      `Publish version ${version.versionNumber}? It can no longer be changed, and suppliers can apply to it.`,
    )
  const archive = () => run(() => archiveCriteriaSet(setId), 'Archive this criteria set? Suppliers can no longer apply to it.')

  return (
    <>
      <p>
        <Link to="/criteria">← Criteria sets</Link>
      </p>
      <ErrorMessage error={set.error ?? versions.error} />
      {set.data && (
        <>
          <h1>
            {set.data.name} {archived && <span className="badge badge-neutral">Archived</span>}
          </h1>
          {set.data.description && <p className="muted">{set.data.description}</p>}
        </>
      )}
      <ErrorMessage error={actionError} />

      {list.length > 0 && (
        <section className="card">
          <h2>Versions</h2>
          <div className="inline-form">
            {list.map((v) => (
              <button
                key={v.id}
                className={v.id === current?.id ? 'small' : 'small secondary'}
                disabled={locked}
                onClick={() => setChosenId(v.id)}
              >
                v{v.versionNumber} · {versionStatusLabel[v.status]}
              </button>
            ))}
          </div>
          {!archived && (
            <div className="inline-form" style={{ marginTop: 12 }}>
              {!hasDraft && (
                <button className="secondary" disabled={locked} onClick={newDraft}>
                  New version (copy of the latest published)
                </button>
              )}
              <button className="secondary" disabled={locked} onClick={archive}>
                Archive set
              </button>
            </div>
          )}
        </section>
      )}

      {current && (
        <VersionPanel
          key={`${current.id}:${reload}`}
          setId={setId}
          version={current}
          editable={current.status === 'DRAFT' && !archived}
          documentTypes={types.data}
          documentTypesError={types.error}
          busy={locked}
          change={change}
          onPublish={() => publish(current)}
        />
      )}
    </>
  )
}

/** The draft if there is one, else the newest version. */
function defaultVersion(list: CriteriaVersionSummary[]): CriteriaVersionSummary | undefined {
  return list.find((v) => v.status === 'DRAFT') ?? [...list].sort((a, b) => b.versionNumber - a.versionNumber)[0]
}

interface VersionPanelProps {
  setId: number
  version: CriteriaVersionSummary
  editable: boolean
  /** null while loading, or if loading failed. */
  documentTypes: DocumentType[] | null
  documentTypesError: unknown
  /** A change is being sent: no second one may start. */
  busy: boolean
  change: (action: () => Promise<unknown>) => Promise<void>
  onPublish: () => void
}

function VersionPanel(props: VersionPanelProps) {
  const { setId, version, editable, documentTypes, documentTypesError, busy, change, onPublish } = props
  const detail = useLoad(() => getVersion(setId, version.id), `${version.id}`)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [error, setError] = useState<unknown>(null)
  const typeName = (code: string) => documentTypes?.find((t) => t.code === code)?.name ?? code

  async function remove(requirement: Requirement) {
    if (!window.confirm(`Remove "${requirement.name}"?`)) return
    setError(null)
    try {
      await change(() => removeRequirement(setId, version.id, requirement.id))
    } catch (e) {
      setError(e)
    }
  }

  const requirements = detail.data?.requirements ?? []

  return (
    <section className="card">
      <h2>
        Version {version.versionNumber}: {versionStatusLabel[version.status]}
      </h2>
      <p className="muted">
        Created {formatDateTime(version.createdAt)}
        {version.publishedAt && ` · published ${formatDateTime(version.publishedAt)}`}
      </p>
      <ErrorMessage error={detail.error ?? error} />
      {detail.data && requirements.length === 0 && (
        <p className="muted">No requirements yet.{editable && ' Add at least one to publish this version.'}</p>
      )}
      {requirements.length > 0 && (
        <div className="table-scroll">
          <table className="table">
            <thead>
              <tr>
                <th>Requirement</th>
                <th>Rule</th>
                <th>Mandatory</th>
                <th>Weight</th>
                {editable && <th />}
              </tr>
            </thead>
            <tbody>
              {requirements.map((r) =>
                editingId === r.id ? (
                  <tr key={r.id}>
                    <td colSpan={5}>
                      <RequirementForm
                        editing={r}
                        documentTypes={documentTypes}
                        documentTypesError={documentTypesError}
                        busy={busy}
                        onSave={(input) => change(() => replaceRequirement(setId, version.id, r.id, input))}
                        onCancel={() => setEditingId(null)}
                      />
                    </td>
                  </tr>
                ) : (
                  <tr key={r.id}>
                    <td>
                      <strong>{r.name}</strong>
                      {r.description && <div className="muted">{r.description}</div>}
                    </td>
                    <td>
                      {ruleTypeLabel[r.ruleType]}
                      <div className="muted">{describeParams(r, typeName)}</div>
                    </td>
                    <td>{r.mandatory ? 'Yes' : 'No'}</td>
                    <td>{r.weight}</td>
                    {editable && (
                      <td>
                        <div className="inline-form">
                          <button className="small secondary" disabled={busy} onClick={() => setEditingId(r.id)}>
                            Edit
                          </button>
                          <button className="small secondary" disabled={busy} onClick={() => remove(r)}>
                            Remove
                          </button>
                        </div>
                      </td>
                    )}
                  </tr>
                ),
              )}
            </tbody>
          </table>
        </div>
      )}
      {editable && (
        <button style={{ marginTop: 12 }} disabled={busy || requirements.length === 0} onClick={onPublish}>
          Publish v{version.versionNumber}
        </button>
      )}
      {!editable && version.status === 'PUBLISHED' && (
        <p className="muted">A published version cannot change. Create a new version to edit the requirements.</p>
      )}
      {editable && editingId === null && (
        <>
          <h3>Add a requirement</h3>
          <RequirementForm
            documentTypes={documentTypes}
            documentTypesError={documentTypesError}
            busy={busy}
            onSave={(input) => change(() => addRequirement(setId, version.id, input))}
          />
        </>
      )}
    </section>
  )
}

/** The parameters in words, e.g. "Any of: ISO 9001 · at least 30 days left". */
function describeParams(requirement: Requirement, typeName: (code: string) => string): string {
  const p = requirement.params
  switch (requirement.ruleType) {
    case 'DOCUMENT_VALID':
      return `Any of: ${((p.documentTypes as string[]) ?? []).map(typeName).join(', ')} · at least ${String(p.minRemainingDays)} days left`
    case 'MIN_EXPERIENCE_YEARS':
      return `At least ${String(p.years)} years`
    case 'MANUAL_CHECK':
      return String(p.guidance)
  }
}
