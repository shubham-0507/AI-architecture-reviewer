package com.reviewer.rule;

import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.WhileStmt;
import com.github.javaparser.ast.type.Type;
import com.reviewer.domain.ProjectAST;
import com.reviewer.dto.Violation;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class DatabaseAnalyzerRule implements ArchitectureRule {

    @Override
    public List<Violation> evaluate(ProjectAST project) {
        return project.compilationUnits().stream().flatMap(unit -> unit.findAll(ClassOrInterfaceDeclaration.class).stream())
                .flatMap(declaration -> evaluateClass(declaration).stream()).toList();
    }

    private List<Violation> evaluateClass(ClassOrInterfaceDeclaration declaration) {
        Set<String> repositoryFields = new HashSet<>();
        for (FieldDeclaration field : declaration.getFields()) {
            if (isRepositoryType(field.getElementType())) field.getVariables().forEach(variable -> repositoryFields.add(variable.getNameAsString()));
        }
        return java.util.stream.Stream.of(declaration.findAll(ForStmt.class).stream(), declaration.findAll(ForEachStmt.class).stream(), declaration.findAll(WhileStmt.class).stream())
                .flatMap(stream -> stream).flatMap(loop -> loop.findAll(MethodCallExpr.class).stream())
                .filter(call -> call.getScope().filter(NameExpr.class::isInstance).map(NameExpr.class::cast)
                        .map(NameExpr::getNameAsString).filter(repositoryFields::contains).isPresent())
                .map(call -> violation(call)).toList();
    }

    private boolean isRepositoryType(Type type) {
        return type.asString().replaceAll("<.*>", "").trim().endsWith("Repository");
    }

    private Violation violation(MethodCallExpr call) {
        String file = call.findCompilationUnit().flatMap(unit -> unit.getStorage().map(storage -> storage.getPath().toString())).orElse("unknown");
        return new Violation("DatabaseAnalyzerRule", "Repository call '" + call.getNameAsString()
                + "' occurs inside a loop and may cause an N+1 query.", file, call.getBegin().map(position -> position.line).orElse(1));
    }
}
