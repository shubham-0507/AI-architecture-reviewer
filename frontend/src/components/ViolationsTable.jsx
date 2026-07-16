import { useMemo, useState } from 'react';

export default function ViolationsTable({ violations }) {
  const [sort, setSort] = useState({ field: 'ruleName', direction: 'asc' });
  const sorted = useMemo(() => [...violations].sort((left, right) => { const comparison = String(left[sort.field]).localeCompare(String(right[sort.field]), undefined, { numeric: true }); return sort.direction === 'asc' ? comparison : -comparison; }), [violations, sort]);
  function toggle(field) { setSort((current) => ({ field, direction: current.field === field && current.direction === 'asc' ? 'desc' : 'asc' })); }
  return <section className="table-card"><h3>Architecture Violations</h3><div className="table-wrap"><table><thead><tr>{[['ruleName', 'Rule'], ['fileName', 'File'], ['lineNumber', 'Line'], ['description', 'Description']].map(([field, label]) => <th key={field}><button onClick={() => toggle(field)}>{label}{sort.field === field ? (sort.direction === 'asc' ? ' ↑' : ' ↓') : ''}</button></th>)}</tr></thead><tbody>{sorted.map((violation, index) => <tr key={`${violation.ruleName}-${violation.fileName}-${violation.lineNumber}-${index}`}><td>{violation.ruleName}</td><td className="path">{violation.fileName}</td><td>{violation.lineNumber}</td><td>{violation.description}</td></tr>)}</tbody></table>{!sorted.length && <p className="empty">No violations were detected by the configured rules.</p>}</div></section>;
}
