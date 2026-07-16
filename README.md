# AI Architecture Reviewer

Full-stack architecture analysis platform. The Spring Boot API accepts an absolute local project path or a public HTTPS GitHub repository URL, analyzes Java source with JavaParser, builds a dependency graph, runs architecture/security/database rules, and produces an AI summary and PDF report.

## Start the backend

```powershell
$env:GEMINI_API_KEY = "your-key"
& '.\.tools\apache-maven-3.9.16\bin\mvn.cmd' spring-boot:run
```

## Start the frontend

```powershell
cd frontend
npm install
npm run dev
```

The Vite development server runs at `http://localhost:5173` and proxies API requests to Spring Boot on port 8080.

## API

`POST /api/v1/analyze`

```json
{ "source": "https://github.com/organization/project" }
```

`source` can also be an absolute local path. `POST /api/v1/analyze/report/download` accepts an `AnalysisReport` JSON object and responds with a PDF attachment.
