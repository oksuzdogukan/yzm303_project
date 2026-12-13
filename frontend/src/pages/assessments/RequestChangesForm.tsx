import { useState, type FormEvent } from 'react'
import { requestChanges, type AssessmentDetail } from '../../api/assessments'

interface Props {
  assessmentId: number
  busy: boolean
  onSubmit: (run: () => Promise<AssessmentDetail>) => void
}

/** Reviewer tells the supplier what is missing (FR-09). The note is required. */
export default function RequestChangesForm({ assessmentId, busy, onSubmit }: Props) {
  const [open, setOpen] = useState(false)
  const [note, setNote] = useState('')

  if (!open) {
    return (
      <button className="secondary" onClick={() => setOpen(true)}>
        Request missing documents
      </button>
    )
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    onSubmit(() => requestChanges(assessmentId, note))
  }

  return (
    <form className="stack" onSubmit={submit}>
      <label>
        Note to the supplier (what is missing?)
        <textarea required maxLength={2000} value={note} onChange={(e) => setNote(e.target.value)} />
      </label>
      <div className="button-row">
        <button type="submit" disabled={busy || !note.trim()}>
          Send
        </button>
        <button type="button" className="secondary" onClick={() => setOpen(false)}>
          Cancel
        </button>
      </div>
    </form>
  )
}
