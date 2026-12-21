import { Link, useSearchParams } from 'react-router'
import { compareSuppliers } from '../../api/search'
import ErrorMessage from '../../components/ErrorMessage'
import { AssessmentBadge, ResultBadge } from '../../components/StatusBadge'
import { useLoad } from '../../useLoad'

/**
 * Suppliers side by side against one criteria version. The URL holds the selection
 * (/suppliers/compare?version=20&ids=10,11), so the page can be bookmarked or shared.
 */
export default function ComparePage() {
  const [params] = useSearchParams()
  const version = Number(params.get('version'))
  const ids = (params.get('ids') ?? '').split(',').filter(Boolean).map(Number)
  const { data, error, loading } = useLoad(() => compareSuppliers(version, ids), params.toString())

  return (
    <>
      <h1>Comparison</h1>
      <p>
        <Link to="/suppliers">← Back to search</Link>
      </p>
      <ErrorMessage error={error} />
      {loading && <p>Loading…</p>}
      {data && (
        <>
          <p className="muted">
            Criteria: {data.criteriaSetName} v{data.criteriaVersionNumber}. "Preview": the supplier has not applied for this version; the
            result was calculated now from current documents, and manual criteria await a reviewer.
          </p>
          <div className="table-scroll">
            <table className="table compare">
              <thead>
                <tr>
                  <th>Criterion</th>
                  {data.suppliers.map((s) => (
                    <th key={s.supplierId}>
                      {s.name}
                      <div className="muted">
                        {s.source === 'ASSESSMENT' && s.assessmentId !== null ? (
                          <Link to={`/assessments/${s.assessmentId}`}>Application #{s.assessmentId}</Link>
                        ) : (
                          'Preview'
                        )}
                        {s.assessmentStatus && (
                          <>
                            {' '}
                            <AssessmentBadge status={s.assessmentStatus} />
                          </>
                        )}
                      </div>
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                <tr className="score-row">
                  <td>
                    Score
                    <div className="muted">Met weight / total weight</div>
                  </td>
                  {data.suppliers.map((s) => (
                    <td key={s.supplierId}>
                      <div className="score">
                        <div className="score-bar" style={{ width: `${s.score}%` }} />
                      </div>
                      <strong>{s.score}</strong> / 100
                      <div className={s.allMandatoryMet ? 'text-good' : 'text-bad'}>
                        {s.allMandatoryMet ? '✓ All mandatory criteria met' : '✗ Mandatory criteria not met'}
                      </div>
                    </td>
                  ))}
                </tr>
                {data.rows.map((row) => (
                  <tr key={row.requirementId ?? row.name}>
                    <td>
                      {row.name}
                      <div className="muted">
                        {row.mandatory ? 'Mandatory' : 'Optional'} · weight {row.weight}
                      </div>
                    </td>
                    {row.cells.map((cell, i) => (
                      <td key={i}>
                        <ResultBadge status={cell.status} />
                        <div className="muted">{cell.reason}</div>
                      </td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}
    </>
  )
}
