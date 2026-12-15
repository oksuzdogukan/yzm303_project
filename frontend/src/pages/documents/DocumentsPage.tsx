import { useState } from 'react'
import { downloadDocument, listDocuments, listDocumentTypes, type SupplierDocument } from '../../api/documents'
import { useSession } from '../../auth/session'
import ErrorMessage from '../../components/ErrorMessage'
import { DocumentBadge } from '../../components/StatusBadge'
import { formatDate, formatDateTime } from '../../labels'
import { useLoad } from '../../useLoad'
import UploadForm from './UploadForm'

const loadPage = async () => {
  const [documents, types] = await Promise.all([listDocuments(), listDocumentTypes()])
  return { documents, types }
}

/** A supplier's own documents: upload, see when they expire, download. */
export default function DocumentsPage() {
  const session = useSession()
  const { data, setData, error, loading } = useLoad(loadPage, session?.label ?? '')
  const [downloadError, setDownloadError] = useState<unknown>(null)

  async function download(document: SupplierDocument) {
    setDownloadError(null)
    try {
      await downloadDocument(document)
    } catch (e) {
      setDownloadError(e)
    }
  }

  // While another user's data loads, the old list must not stay on the screen.
  if (loading) return <p>Loading…</p>
  if (!data) return <ErrorMessage error={error} />

  const typeName = (code: string) => data.types.find((type) => type.code === code)?.name ?? code

  return (
    <>
      <h1>My documents</h1>
      <p className="muted">To renew a document, upload the new one. Earlier uploads stay in the list.</p>
      <UploadForm
        types={data.types}
        onUploaded={(created) => setData({ ...data, documents: [created, ...data.documents] })}
      />
      <ErrorMessage error={downloadError} />
      {data.documents.length === 0 && <p className="muted">No documents yet.</p>}
      {data.documents.length > 0 && (
        <div className="table-scroll">
          <table className="table">
            <thead>
              <tr>
                <th>Document type</th>
                <th>Status</th>
                <th>Issued</th>
                <th>Expires</th>
                <th>File</th>
                <th>Uploaded</th>
              </tr>
            </thead>
            <tbody>
              {data.documents.map((d) => (
                <tr key={d.id}>
                  <td>{typeName(d.typeCode)}</td>
                  <td>
                    <DocumentBadge status={d.status} />
                  </td>
                  <td>{formatDate(d.issueDate)}</td>
                  <td>{d.expiryDate ? formatDate(d.expiryDate) : 'Does not expire'}</td>
                  <td>
                    {d.filename}{' '}
                    <button className="secondary small" onClick={() => download(d)} aria-label={`Download ${d.filename}`}>
                      Download
                    </button>
                  </td>
                  <td>{formatDateTime(d.uploadedAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  )
}
