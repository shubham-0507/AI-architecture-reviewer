import axios from 'axios';

const client = axios.create({ baseURL: '/api/v1' });

export async function analyze(source) {
  const { data } = await client.post('/analyze', { source });
  return data;
}

export async function downloadPdf(report) {
  const response = await client.post('/analyze/report/download', report, { responseType: 'blob' });
  const url = URL.createObjectURL(response.data);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = `architecture-review-${report.reportId}.pdf`;
  anchor.click();
  URL.revokeObjectURL(url);
}
