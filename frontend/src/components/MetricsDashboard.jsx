function Metric({ label, value }) { return <article className="metric"><span>{label}</span><strong>{value.toLocaleString()}</strong></article>; }

export default function MetricsDashboard({ metadata, summary, violations }) {
  return <div className="dashboard">
    <div className="metric-grid"><Metric label="Classes" value={metadata.totalClasses} /><Metric label="Methods" value={metadata.totalMethods} /><Metric label="Source files" value={metadata.totalSourceFiles} /><Metric label="Lines of code" value={metadata.totalLinesOfCode} /><Metric label="Violations" value={violations} /></div>
    <article className="summary"><h3>AI Executive Summary</h3>{summary.split(/\n\s*\n/).map((paragraph, index) => <p key={index}>{paragraph}</p>)}</article>
  </div>;
}
