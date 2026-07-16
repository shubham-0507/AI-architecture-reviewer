import { useState } from 'react';

export default function InputArea({ onAnalyze, loading }) {
  const [source, setSource] = useState('');
  function submit(event) { event.preventDefault(); if (source.trim()) onAnalyze(source.trim()); }
  return <form className="input-card" onSubmit={submit}>
    <label htmlFor="source">GitHub repository URL or absolute local project path</label>
    <div className="input-row"><input id="source" value={source} onChange={(event) => setSource(event.target.value)} placeholder="https://github.com/org/project or C:\\work\\project" required />
      <button type="submit" disabled={loading}>{loading ? 'Analyzing…' : 'Analyze project'}</button></div>
    <small>GitHub repositories must be publicly accessible over HTTPS.</small>
  </form>;
}
