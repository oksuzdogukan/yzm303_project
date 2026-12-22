// Fills an empty LocalReady with demo data through the REST API, like real users would.
//
//   docker compose up --build       (normal profile, not "dev")
//   node scripts/seed-demo.mjs      (Node 24; no packages needed)
//
// Every rule of the backend applies, so the data is always valid. Dates are relative to today.
// For demos only: all accounts share the password below.

const API = (process.env.API_URL ?? 'http://localhost:8080') + '/api'
const PASSWORD = 'localready-demo-2026'
const ANADOLU = { buyer: 'buyer@anadolu.example', reviewer: 'reviewer@anadolu.example' }
const MARMARA = { buyer: 'buyer@marmara.example', reviewer: 'reviewer@marmara.example' }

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

const validDocument = (type, minRemainingDays) => ({ documentTypes: [type], minRemainingDays })

/** Registers a buyer company with one reviewer and one published criteria set. */
async function createBuyer(emails, company, shortName, set) {
  const buyer = await register(emails.buyer, `${shortName} Buyer`, 'BUYER', company)
  await call('POST', '/organization/users/reviewers', buyer, {
    email: emails.reviewer, fullName: `${shortName} Reviewer`, password: PASSWORD,
  })
  const { id: setId } = await call('POST', '/criteria-sets', buyer, { name: set.name, description: set.description })
  const [{ id: versionId }] = await call('GET', `/criteria-sets/${setId}/versions`, buyer)   // draft v1
  const version = `/criteria-sets/${setId}/versions/${versionId}`
  for (const [name, ruleType, params, mandatory, weight] of set.requirements) {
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
  await call('POST', `/assessments/${id}/decide`, reviewer)
}

/** Stops with a clear message when the data would be useless. */
async function checkBackend() {
  await call('GET', '/health').catch(() => {
    throw new Error(`No backend at ${API}. Start it with "docker compose up --build" and wait until it is ready.`)
  })
  const isDev = await call('GET', '/dev/users').then(() => true, () => false)
  if (isDev) throw new Error('The backend runs with the "dev" profile, which has its own demo data. Start it without that profile.')
}

const exists = (email) => login(email).then(() => true, () => false)

/** Anadolu Makina with three suppliers: two decided applications, one waiting for a live review. */
async function seedAnadolu() {
  const versionId = await createBuyer(ANADOLU, 'Anadolu Makina', 'Anadolu', {
    name: 'Welding subcontractor qualification',
    description: 'What a welding subcontractor needs to work with us',
    requirements: [
      ['Valid ISO 9001', 'DOCUMENT_VALID', validDocument('ISO_9001', 30), true, 3],
      ['OHS certificate', 'DOCUMENT_VALID', validDocument('ISO_45001', 0), true, 3],
      ['At least 5 years of experience', 'MIN_EXPERIENCE_YEARS', { years: 5 }, true, 2],
      ['Reference projects', 'MANUAL_CHECK', { guidance: 'Check the reference project documents' }, true, 2],
      ['ISO 14001', 'DOCUMENT_VALID', validDocument('ISO_14001', 0), false, 1],
    ],
  })
  const reviewer = await login(ANADOLU.reviewer)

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
  await apply(yildiz, versionId)

  // Demir Metal: ISO 45001 expired two months ago.
  await upload(demir, 'Demir Metal San.', 'ISO_9001', -365, 365)
  await upload(demir, 'Demir Metal San.', 'ISO_45001', -1000, -60)
  await reviewAndDecide(reviewer, await apply(demir, versionId), 'Three reference projects checked')

  // Cam Boya: ISO 9001 has 10 days left (30 required) and only 3 years of experience.
  await upload(cam, 'Cam Boya Ltd.', 'ISO_9001', -1085, 10)
  await upload(cam, 'Cam Boya Ltd.', 'ISO_45001', -365, 365)
  await upload(cam, 'Cam Boya Ltd.', 'ISO_14001', -365, 730)
  await reviewAndDecide(reviewer, await apply(cam, versionId), 'Two welding projects checked')
}

/** Marmara Otomotiv: other criteria and no applications yet, so a supplier can apply live. */
async function seedMarmara() {
  await createBuyer(MARMARA, 'Marmara Otomotiv', 'Marmara', {
    name: 'Painting subcontractor qualification',
    description: 'What a painting subcontractor needs to work with us',
    requirements: [
      ['Valid ISO 9001', 'DOCUMENT_VALID', validDocument('ISO_9001', 0), true, 3],
      ['Environmental certificate', 'DOCUMENT_VALID', validDocument('ISO_14001', 0), true, 3],
      ['At least 2 years of experience', 'MIN_EXPERIENCE_YEARS', { years: 2 }, true, 2],
    ],
  })
}

/** Adds only the buyers that are missing, so it is safe to run again. */
async function main() {
  await checkBackend()
  let added = 0
  for (const [name, emails, seed] of [['Anadolu Makina', ANADOLU, seedAnadolu], ['Marmara Otomotiv', MARMARA, seedMarmara]]) {
    if (await exists(emails.buyer)) {
      console.log(`${name}: already there, not changed`)
    } else {
      await seed()
      added++
      console.log(`${name}: added`)
    }
  }
  if (added === 0) return
  console.log(`
Password of every demo account: ${PASSWORD}

  Anadolu Makina     ${ANADOLU.buyer}, ${ANADOLU.reviewer}
  Marmara Otomotiv   ${MARMARA.buyer}, ${MARMARA.reviewer}
  Suppliers          info@yildiz.example, info@demir.example, info@cam.example`)
}

main().catch((error) => {
  console.error(error.message)
  process.exitCode = 1
})
