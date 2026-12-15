import { useState, type FormEvent } from 'react'
import { uploadDocument, type DocumentType, type SupplierDocument } from '../../api/documents'
import ErrorMessage from '../../components/ErrorMessage'

const MAX_BYTES = 10 * 1024 * 1024 // same limit as the backend

interface Props {
  types: DocumentType[]
  onUploaded: (document: SupplierDocument) => void
}

/**
 * The inputs' names are the field names of POST /api/documents, so the browser collects the form.
 * The backend checks everything again; the checks here only save the user a wait.
 */
export default function UploadForm({ types, onUploaded }: Props) {
  const [noExpiry, setNoExpiry] = useState(false)
  const [error, setError] = useState<unknown>(null)
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = event.currentTarget
    const data = new FormData(form)
    const file = data.get('file')
    if (file instanceof File && file.size > MAX_BYTES) {
      setError(new Error('The file is too large. The maximum size is 10 MB.'))
      return
    }

    setBusy(true)
    setError(null)
    try {
      onUploaded(await uploadDocument(data))
      form.reset()
      setNoExpiry(false)
    } catch (e) {
      setError(e)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="card search-form" onSubmit={submit}>
      <div className="grid">
        <label>
          Document type
          <select name="typeCode" required defaultValue="">
            <option value="" disabled>
              Choose…
            </option>
            {types.map((type) => (
              <option key={type.code} value={type.code}>
                {type.name}
              </option>
            ))}
          </select>
        </label>
        <label>
          File (PDF, JPG or PNG, at most 10 MB)
          <input type="file" name="file" required accept=".pdf,.jpg,.jpeg,.png" />
        </label>
        <label>
          Issue date
          <input type="date" name="issueDate" required />
        </label>
        {/* A disabled input is not sent: the backend then stores "does not expire". */}
        <label>
          Expiry date
          <input type="date" name="expiryDate" required disabled={noExpiry} />
        </label>
      </div>
      <div className="stack">
        <label className="check">
          <input type="checkbox" checked={noExpiry} onChange={(e) => setNoExpiry(e.target.checked)} />
          This document does not expire
        </label>
        <div className="button-row">
          <button type="submit" disabled={busy}>
            {busy ? 'Uploading…' : 'Upload'}
          </button>
        </div>
      </div>
      <ErrorMessage error={error} />
    </form>
  )
}
