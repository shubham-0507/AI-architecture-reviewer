package com.reviewer.rule;

import com.reviewer.domain.ProjectAST;
import com.reviewer.dto.Violation;

import java.util.List;

public interface ArchitectureRule {

    List<Violation> evaluate(ProjectAST project);
}
