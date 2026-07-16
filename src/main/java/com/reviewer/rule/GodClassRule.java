package com.reviewer.rule;

import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.reviewer.domain.ProjectAST;
import com.reviewer.dto.Violation;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class GodClassRule implements ArchitectureRule {

    private static final String RULE_NAME = "GodClassRule";
    private static final int MAXIMUM_METHODS = 30;
    private static final int MAXIMUM_LINES = 1000;

    @Override
    public List<Violation> evaluate(ProjectAST project) {
        List<Violation> violations = new ArrayList<>();
        project.compilationUnits().forEach(unit -> unit.findAll(ClassOrInterfaceDeclaration.class)
                .forEach(declaration -> evaluateClass(declaration, violations)));
        return violations;
    }

    private void evaluateClass(ClassOrInterfaceDeclaration declaration, List<Violation> violations) {
        int methodCount = declaration.getMethods().size();
        int lineCount = declaration.getRange().map(range -> range.end.line - range.begin.line + 1).orElse(0);
        if (methodCount > MAXIMUM_METHODS || lineCount > MAXIMUM_LINES) {
            String reasons = (methodCount > MAXIMUM_METHODS ? methodCount + " methods" : "")
                    + (methodCount > MAXIMUM_METHODS && lineCount > MAXIMUM_LINES ? " and " : "")
                    + (lineCount > MAXIMUM_LINES ? lineCount + " lines" : "");
            violations.add(new Violation(RULE_NAME,
                    "Class '" + declaration.getNameAsString() + "' is a potential god class with " + reasons + ".",
                    declaration.findCompilationUnit().flatMap(unit -> unit.getStorage().map(storage -> storage.getPath().toString())).orElse("unknown"),
                    declaration.getBegin().map(position -> position.line).orElse(1)));
        }
    }
}
