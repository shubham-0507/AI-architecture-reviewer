import { useState } from 'react';
import { analyze, downloadPdf } from './api';
import InputArea from './components/InputArea';
import MetricsDashboard from './components/MetricsDashboard';
import DependencyGraph from './components/DependencyGraph';
import ViolationsTable from './components/ViolationsTable';

export default function App() {
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  async function handleAnalyze(source) {
    setLoading(true); setError('');
    try { setReport(await analyze(source)); }
    catch (requestError) { setError(requestError.response?.data?.detail || 'Analysis failed. Ensure the backend is running and the source is accessible.'); }
    finally { setLoading(false); }
  }

  return <main className="app-shell">
    <header><p className="eyebrow">ENGINEERING INTELLIGENCE</p><h1>AI Architecture Reviewer</h1><p>Inspect Spring Boot projects, surface risks, and map dependencies.</p></header>
    <InputArea onAnalyze={handleAnalyze} loading={loading} />
    {error && <div className="error" role="alert">{error}</div>}
    {report && <section className="results">
      <div className="section-heading"><h2>Review report</h2><button className="secondary" onClick={() => downloadPdf(report)}>Export PDF</button></div>
      <MetricsDashboard metadata={report.metadata} summary={report.aiExecutiveSummary} violations={report.violations.length} />
      <DependencyGraph graph={report.dependencyGraph} />
      <ViolationsTable violations={report.violations} />
    </section>}
  </main>;
}
