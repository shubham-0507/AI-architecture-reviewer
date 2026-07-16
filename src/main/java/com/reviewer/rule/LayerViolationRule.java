package com.reviewer.rule;

import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.type.Type;
import com.reviewer.domain.ProjectAST;
import com.reviewer.dto.Violation;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class LayerViolationRule implements ArchitectureRule {

    private static final String RULE_NAME = "LayerViolationRule";

    @Override
    public List<Violation> evaluate(ProjectAST project) {
        return project.compilationUnits().stream()
                .flatMap(unit -> unit.findAll(ClassOrInterfaceDeclaration.class).stream())
                .filter(declaration -> declaration.getNameAsString().endsWith("Controller"))
                .flatMap(controller -> evaluateController(controller).stream())
                .toList();
    }

    private List<Violation> evaluateController(ClassOrInterfaceDeclaration controller) {
        Set<String> repositoryFields = new HashSet<>();
        List<Violation> violations = new java.util.ArrayList<>();

        for (FieldDeclaration field : controller.getFields()) {
            if (isRepositoryType(field.getElementType())) {
                field.getVariables().forEach(variable -> {
                    repositoryFields.add(variable.getNameAsString());
                    violations.add(violation(controller, field.getBegin().map(position -> position.line).orElse(1),
                            "Controller directly injects repository '" + variable.getNameAsString() + "'. Depend on a service instead."));
                });
            }
        }

        for (ConstructorDeclaration constructor : controller.getConstructors()) {
            constructor.getParameters().stream()
                    .filter(parameter -> isRepositoryType(parameter.getType()))
                    .forEach(parameter -> {
                        repositoryFields.add(parameter.getNameAsString());
                        violations.add(violation(controller, parameter.getBegin().map(position -> position.line).orElse(1),
                                "Controller directly injects repository '" + parameter.getNameAsString() + "'. Depend on a service instead."));
                    });
        }

        for (MethodCallExpr call : controller.findAll(MethodCallExpr.class)) {
            if (call.getScope().filter(NameExpr.class::isInstance)
                    .map(NameExpr.class::cast)
                    .map(NameExpr::getNameAsString)
                    .filter(repositoryFields::contains)
                    .isPresent()) {
                violations.add(violation(controller, call.getBegin().map(position -> position.line).orElse(1),
                        "Controller calls repository method '" + call.getNameAsString() + "' directly. Route the operation through a service."));
            }
        }
        return violations;
    }

    private boolean isRepositoryType(Type type) {
        return type.asString().replaceAll("<.*>", "").trim().endsWith("Repository");
    }

    private Violation violation(ClassOrInterfaceDeclaration controller, int line, String description) {
        String fileName = controller.findCompilationUnit()
                .flatMap(unit -> unit.getStorage().map(storage -> storage.getPath().toString()))
                .orElse("unknown");
        return new Violation(RULE_NAME, description, fileName, line);
    }
}
