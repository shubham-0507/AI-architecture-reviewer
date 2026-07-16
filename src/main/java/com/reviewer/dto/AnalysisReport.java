package com.reviewer.dto;

import java.util.List;

public record AnalysisReport(String reportId, ProjectMetadata metadata, List<Violation> violations,
                             DependencyGraph dependencyGraph, String aiExecutiveSummary) {
}
