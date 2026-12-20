import { apiGet, apiGetFile, apiPost } from './client'

export type DocumentStatus = 'VALID' | 'EXPIRING_SOON' | 'EXPIRED'

export interface SupplierDocument {
  id: number
  typeCode: string
  issueDate: string
  expiryDate: string | null // null = does not expire
  status: DocumentStatus
  filename: string
  contentType: string
  sizeBytes: number
  sha256: string
  uploadedAt: string
}

export interface DocumentType {
  code: string
  name: string
}

export const listDocuments = () => apiGet<SupplierDocument[]>('/documents')

export const getDocument = (id: number) => apiGet<SupplierDocument>(`/documents/${id}`)

export const listDocumentTypes = () => apiGet<DocumentType[]>('/documents/types')

/** Form fields: file, typeCode, issueDate and, if the document expires, expiryDate. */
export const uploadDocument = (form: FormData) => apiPost<SupplierDocument>('/documents', form)

/** A plain link cannot send the login header, so the file is fetched first and then saved. */
export async function downloadDocument(document: SupplierDocument): Promise<void> {
  const url = URL.createObjectURL(await apiGetFile(`/documents/${document.id}/file`))
  const link = window.document.createElement('a')
  link.href = url
  link.download = document.filename
  link.click()
  URL.revokeObjectURL(url)
}
