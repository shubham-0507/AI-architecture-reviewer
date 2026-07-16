package com.reviewer.service;

import com.reviewer.domain.ProjectAST;
import com.reviewer.dto.AnalysisReport;
import com.reviewer.dto.DependencyGraph;
import com.reviewer.dto.Violation;
import com.reviewer.parser.JavaParserService;
import com.reviewer.rule.ArchitectureRule;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class ProjectAnalyzerService {

    private final JavaParserService javaParserService;
    private final List<ArchitectureRule> rules;
    private final AiReviewService aiReviewService;
    private final DependencyGraphService dependencyGraphService;
    private final GitCloneService gitCloneService;

    public ProjectAnalyzerService(JavaParserService javaParserService, List<ArchitectureRule> rules,
                                  AiReviewService aiReviewService, DependencyGraphService dependencyGraphService,
                                  GitCloneService gitCloneService) {
        this.javaParserService = javaParserService;
        this.rules = rules;
        this.aiReviewService = aiReviewService;
        this.dependencyGraphService = dependencyGraphService;
        this.gitCloneService = gitCloneService;
    }

    public AnalysisReport analyze(String source) {
        if (isGithubUrl(source)) {
            GitCloneService.ClonedRepository repository = gitCloneService.cloneGithubRepository(source);
            try {
                return analyzeLocalProject(repository.directory().toString());
            } finally {
                javaParserService.releaseFileSystemResources();
                repository.close();
            }
        }
        return analyzeLocalProject(source);
    }

    private AnalysisReport analyzeLocalProject(String projectPath) {
        ProjectAST project = javaParserService.parseProject(projectPath);
        List<Violation> violations = rules.stream()
                .flatMap(rule -> rule.evaluate(project).stream())
                .sorted(Comparator.comparing(Violation::fileName).thenComparingInt(Violation::lineNumber))
                .toList();
        DependencyGraph dependencyGraph = dependencyGraphService.build(project);
        String executiveSummary = aiReviewService.createExecutiveSummary(project.metadata(), violations);
        return new AnalysisReport(UUID.randomUUID().toString(), project.metadata(), violations, dependencyGraph, executiveSummary);
    }

    private boolean isGithubUrl(String source) {
        return source.trim().toLowerCase(java.util.Locale.ROOT).startsWith("https://github.com/");
    }
}
