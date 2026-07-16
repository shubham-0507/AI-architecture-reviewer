package com.reviewer.service;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import com.reviewer.dto.ProjectMetadata;
import com.reviewer.dto.Violation;

@Service
public class AiReviewService {

    private final ChatClient chatClient;

    public AiReviewService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    public String createExecutiveSummary(ProjectMetadata metadata, List<Violation> violations) {
        String systemPrompt = """
                You are a Principal Engineer reviewing a Java Spring Boot project.
                Produce exactly three concise paragraphs: an executive assessment of architectural health,
                the most important risks ranked by impact, and a practical prioritized refactoring plan.
                Base your assessment only on the supplied structured analysis data.
                """;
        String analysisData = """
                Project metadata:
                totalClasses=%d
                totalMethods=%d
                totalSourceFiles=%d
                totalLinesOfCode=%d

                Violations (rule | file | line | description):
                %s
                """.formatted(metadata.totalClasses(), metadata.totalMethods(), metadata.totalSourceFiles(), metadata.totalLinesOfCode(), formatViolations(violations));

        return "AI Summary disabled. Raw AST Engine Findings:\n\n" + analysisData;
    }

    private String formatViolations(List<Violation> violations) {
        if (violations.isEmpty()) {
            return "No violations detected by the configured rules.";
        }
        return violations.stream()
                .map(violation -> "%s | %s | %d | %s".formatted(violation.ruleName(), violation.fileName(), violation.lineNumber(), violation.description()))
                .reduce((left, right) -> left + "\n" + right)
                .orElseThrow();
    }
}
