package com.reviewer.domain;

import com.github.javaparser.ast.CompilationUnit;
import com.reviewer.dto.ProjectMetadata;

import java.nio.file.Path;
import java.util.List;

public record ProjectAST(Path sourceRoot, List<CompilationUnit> compilationUnits, ProjectMetadata metadata) {
}
