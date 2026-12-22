// Fills an empty LocalReady with demo data through the REST API, like real users would.
//
//   docker compose up --build       (normal profile, not "dev")
//   node scripts/seed-demo.mjs      (Node 24; no packages needed)
//
// Every rule of the backend applies, so the data is always valid. Dates are relative to today.
// For demos only: all accounts share the password below.

const API = (process.env.API_URL ?? 'http://localhost:8080') + '/api'
const PASSWORD = 'localready-demo-2026'
const BUYER = 'buyer@anadolu.example'
const REVIEWER = 'reviewer@anadolu.example'

async function call(method, path, token, body) {
  const headers = token ? { Authorization: `Bearer ${token}` } : {}
  const isForm = body instanceof FormData
  if (body && !isForm) headers['Content-Type'] = 'application/json'
  const response = await fetch(API + path, {
    method,
    headers,
    body: body && !isForm ? JSON.stringify(body) : body,
  })
  const text = await response.text()
  if (!response.ok) {
    const error = new Error(`${method} ${path} -> ${response.status} ${text}`)
    error.status = response.status
    throw error
  }
  return text ? JSON.parse(text) : null
}

const login = async (email) => (await call('POST', '/auth/login', null, { email, password: PASSWORD })).token

async function register(email, fullName, role, organizationName) {
  await call('POST', '/auth/register', null, { email, password: PASSWORD, fullName, role, organizationName })
  return login(email)
}

/** Today plus some days, as yyyy-mm-dd. */
function day(offset) {
  const date = new Date()
  date.setUTCDate(date.getUTCDate() + offset)
  return date.toISOString().slice(0, 10)
}

/** A small but real one-page PDF, so the reviewer can open the downloaded file. ASCII text only. */
function pdf(lines) {
  const text = lines.map((line) => `(${line}) Tj 0 -32 Td`).join(' ')
  const stream = `BT /F1 20 Tf 72 740 Td ${text} ET`
  const objects = [
    '<< /Type /Catalog /Pages 2 0 R >>',
    '<< /Type /Pages /Kids [3 0 R] /Count 1 >>',
    '<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>',
    `<< /Length ${stream.length} >>\nstream\n${stream}\nendstream`,
    '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>',
  ]
  let file = '%PDF-1.4\n'
  const offsets = objects.map((object, i) => {
    const offset = file.length
    file += `${i + 1} 0 obj\n${object}\nendobj\n`
    return offset
  })
  const xref = file.length
  file += `xref\n0 ${objects.length + 1}\n0000000000 65535 f \n`
  file += offsets.map((offset) => `${String(offset).padStart(10, '0')} 00000 n \n`).join('')
  file += `trailer\n<< /Size ${objects.length + 1} /Root 1 0 R >>\nstartxref\n${xref}\n%%EOF\n`
  return file
}

async function upload(token, company, typeCode, issued, expires) {
  const content = pdf(['DEMO DOCUMENT - NOT A REAL CERTIFICATE', typeCode, company, `Valid until ${day(expires)}`])
  const form = new FormData()
  form.append('file', new Blob([content], { type: 'application/pdf' }), `${typeCode.toLowerCase()}.pdf`)
  form.append('typeCode', typeCode)
  form.append('issueDate', day(issued))
  form.append('expiryDate', day(expires))
  await call('POST', '/documents', token, form)
}

async function createCriteria(buyer) {
  const { id: setId } = await call('POST', '/criteria-sets', buyer, {
    name: 'Welding subcontractor qualification',
    description: 'What a welding subcontractor needs to work with us',
  })
  const [{ id: versionId }] = await call('GET', `/criteria-sets/${setId}/versions`, buyer)   // draft v1
  const version = `/criteria-sets/${setId}/versions/${versionId}`
  const document = (type, minRemainingDays) => ({ documentTypes: [type], minRemainingDays })
  const requirements = [
    ['Valid ISO 9001', 'DOCUMENT_VALID', document('ISO_9001', 30), true, 3],
    ['OHS certificate', 'DOCUMENT_VALID', document('ISO_45001', 0), true, 3],
    ['At least 5 years of experience', 'MIN_EXPERIENCE_YEARS', { years: 5 }, true, 2],
    ['Reference projects', 'MANUAL_CHECK', { guidance: 'Check the reference project documents' }, true, 2],
    ['ISO 14001', 'DOCUMENT_VALID', document('ISO_14001', 0), false, 1],
  ]
  for (const [name, ruleType, params, mandatory, weight] of requirements) {
    await call('POST', `${version}/requirements`, buyer, { name, ruleType, params, mandatory, weight })
  }
  await call('POST', `${version}/publish`, buyer)
  return versionId
}

async function apply(supplier, criteriaVersionId) {
  const { id } = await call('POST', '/assessments', supplier, { criteriaVersionId })
  await call('POST', `/assessments/${id}/submit`, supplier)
  return id
}

async function reviewAndDecide(reviewer, id, referenceNote) {
  await call('POST', `/assessments/${id}/start-review`, reviewer)
  const { criteria } = await call('POST', `/assessments/${id}/evaluate`, reviewer)
  const manual = criteria.find((c) => c.ruleType === 'MANUAL_CHECK')
  await call('POST', `/assessments/${id}/criteria/${manual.requirementId}/override`, reviewer, {
    status: 'MET',
    reason: referenceNote,
  })
  return (await call('POST', `/assessments/${id}/decide`, reviewer)).status
}

/** Stops with a clear message when the data would be useless or doubled. */
async function checkBackend() {
  await call('GET', '/health').catch(() => {
    throw new Error(`No backend at ${API}. Start it with "docker compose up --build" and wait until it is ready.`)
  })
  const isDev = await call('GET', '/dev/users').then(() => true, () => false)
  if (isDev) throw new Error('The backend runs with the "dev" profile, which has its own demo data. Start it without that profile.')
  const alreadySeeded = await login(BUYER).then(() => true, () => false)
  if (alreadySeeded) throw new Error('The demo data is already there. Nothing was changed.')
}

async function main() {
  await checkBackend()

  const buyer = await register(BUYER, 'Anadolu Buyer', 'BUYER', 'Anadolu Makina')
  await call('POST', '/organization/users/reviewers', buyer, {
    email: REVIEWER, fullName: 'Anadolu Reviewer', password: PASSWORD,
  })
  const reviewer = await login(REVIEWER)
  const versionId = await createCriteria(buyer)

  const year = new Date().getFullYear()
  const supplier = async (email, fullName, name, sector, city, age, employeeCount) => {
    const token = await register(email, fullName, 'SUPPLIER', name)
    await call('PUT', '/organization/profile', token, { name, sector, city, foundedYear: year - age, employeeCount })
    return token
  }
  const yildiz = await supplier('info@yildiz.example', 'Yıldız Kaynak', 'Yıldız Kaynak Atölyesi', 'Welding', 'Kocaeli', 8, 24)
  const demir = await supplier('info@demir.example', 'Demir Metal', 'Demir Metal San.', 'Welding', 'İstanbul', 6, 40)
  const cam = await supplier('info@cam.example', 'Cam Boya', 'Cam Boya Ltd.', 'Painting', 'Kocaeli', 3, 12)

  // Yıldız Kaynak: no ISO 45001 yet. Submitted only, so the review can be shown live.
  await upload(yildiz, 'Yildiz Kaynak Atolyesi', 'ISO_9001', -730, 243)
  await upload(yildiz, 'Yildiz Kaynak Atolyesi', 'ISO_14001', -1088, 7)
  const live = await apply(yildiz, versionId)

  // Demir Metal: ISO 45001 expired two months ago.
  await upload(demir, 'Demir Metal San.', 'ISO_9001', -365, 365)
  await upload(demir, 'Demir Metal San.', 'ISO_45001', -1000, -60)
  const demirStatus = await reviewAndDecide(reviewer, await apply(demir, versionId), 'Three reference projects checked')

  // Cam Boya: ISO 9001 has 10 days left (30 required) and only 3 years of experience.
  await upload(cam, 'Cam Boya Ltd.', 'ISO_9001', -1085, 10)
  await upload(cam, 'Cam Boya Ltd.', 'ISO_45001', -365, 365)
  await upload(cam, 'Cam Boya Ltd.', 'ISO_14001', -365, 730)
  const camStatus = await reviewAndDecide(reviewer, await apply(cam, versionId), 'Two welding projects checked')

  console.log(`Demo data is ready. Password of every account: ${PASSWORD}

  Buyer      ${BUYER}
  Reviewer   ${REVIEWER}
  Supplier   info@yildiz.example   application #${live}: SUBMITTED, ready for a live review
  Supplier   info@demir.example    ${demirStatus}
  Supplier   info@cam.example      ${camStatus}`)
}

main().catch((error) => {
  console.error(error.message)
  process.exitCode = 1
})
