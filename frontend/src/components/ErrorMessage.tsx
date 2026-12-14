import { ApiError } from '../api/client'

/** Shows a backend error in words; field errors (400) are listed one per line. */
export default function ErrorMessage({ error }: { error: unknown }) {
  if (!error) return null
  const message = error instanceof Error ? error.message : String(error)
  const fields = error instanceof ApiError ? Object.entries(error.fields) : []
  return (
    <div className="alert alert-bad" role="alert">
      {message}
      {fields.length > 0 && (
        <ul>
          {fields.map(([field, text]) => (
            <li key={field}>
              {field}: {text}
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
