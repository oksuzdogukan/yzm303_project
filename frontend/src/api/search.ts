import type { AssessmentStatus, ResultStatus } from './assessments'
import { apiGet, apiPost } from './client'

export interface SupplierMatch {
  supplierId: number
  name: string
  sector: string | null
  city: string | null
  statusForBuyer: AssessmentStatus | null
}

export interface SearchForm {
  name: string
  sector: string
  city: string
  documentTypes: string[]
  statuses: AssessmentStatus[]
}

export function searchSuppliers(form: SearchForm): Promise<SupplierMatch[]> {
  const params = new URLSearchParams()
  if (form.name) params.set('name', form.name)
  if (form.sector) params.set('sector', form.sector)
  if (form.city) params.set('city', form.city)
  form.documentTypes.forEach((type) => params.append('documentType', type))
  form.statuses.forEach((status) => params.append('status', status))
  return apiGet<SupplierMatch[]>(`/suppliers/search?${params}`)
}

export interface Comparison {
  criteriaVersionId: number
  criteriaSetName: string
  criteriaVersionNumber: number
  suppliers: {
    supplierId: number
    name: string
    source: 'ASSESSMENT' | 'PREVIEW'
    assessmentId: number | null
    assessmentStatus: AssessmentStatus | null
    score: number
    allMandatoryMet: boolean
  }[]
  rows: {
    requirementId: number | null
    name: string
    mandatory: boolean
    weight: number
    cells: { status: ResultStatus; reason: string }[]
  }[]
}

export const compareSuppliers = (criteriaVersionId: number, supplierIds: number[]) =>
  apiPost<Comparison>('/suppliers/compare', { criteriaVersionId, supplierIds })
