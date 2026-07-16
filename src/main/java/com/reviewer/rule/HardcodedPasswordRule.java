package com.reviewer.rule;

import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.reviewer.domain.ProjectAST;
import com.reviewer.dto.Violation;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

@Component
public class HardcodedPasswordRule implements ArchitectureRule {

    private static final String RULE_NAME = "HardcodedPasswordRule";
    private static final Pattern SENSITIVE_NAME = Pattern.compile(".*(password|secret).*", Pattern.CASE_INSENSITIVE);

    @Override
    public List<Violation> evaluate(ProjectAST project) {
        return project.compilationUnits().stream()
                .flatMap(unit -> unit.findAll(FieldDeclaration.class).stream())
                .flatMap(field -> field.getVariables().stream()
                        .filter(variable -> SENSITIVE_NAME.matcher(variable.getNameAsString()).matches())
                        .filter(variable -> variable.getInitializer().filter(StringLiteralExpr.class::isInstance).isPresent())
                        .map(variable -> new Violation(RULE_NAME,
                                "Field '" + variable.getNameAsString() + "' contains a plaintext credential. Use externalized secret management.",
                                field.findCompilationUnit().flatMap(unit -> unit.getStorage().map(storage -> storage.getPath().toString())).orElse("unknown"),
                                variable.getBegin().map(position -> position.line).orElse(1))))
                .toList();
    }
}
