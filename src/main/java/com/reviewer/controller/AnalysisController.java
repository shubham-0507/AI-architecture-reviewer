package com.reviewer.controller;

import com.reviewer.dto.AnalysisReport;
import com.reviewer.dto.AnalyzeProjectRequest;
import com.reviewer.dto.AnalysisReport;
import com.reviewer.service.PdfReportService;
import com.reviewer.service.ProjectAnalyzerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analyze")
public class AnalysisController {

    private final ProjectAnalyzerService projectAnalyzerService;
    private final PdfReportService pdfReportService;

    public AnalysisController(ProjectAnalyzerService projectAnalyzerService, PdfReportService pdfReportService) {
        this.projectAnalyzerService = projectAnalyzerService;
        this.pdfReportService = pdfReportService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    public AnalysisReport analyze(@Valid @RequestBody AnalyzeProjectRequest request) {
        return projectAnalyzerService.analyze(request.source());
    }

    @PostMapping("/report/download")
    public ResponseEntity<byte[]> downloadReport(@Valid @RequestBody AnalysisReport report) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=architecture-review-" + report.reportId() + ".pdf")
                .body(pdfReportService.generate(report));
    }
}
