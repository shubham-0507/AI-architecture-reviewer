package com.reviewer.rule;

import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.reviewer.domain.ProjectAST;
import com.reviewer.dto.Violation;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class SecurityAnalyzerRule implements ArchitectureRule {

    private static final Set<String> REQUEST_MAPPING_ANNOTATIONS = Set.of("RequestMapping", "GetMapping", "PostMapping", "PutMapping", "PatchMapping", "DeleteMapping");
    private static final Set<String> SECURITY_ANNOTATIONS = Set.of("PreAuthorize", "RolesAllowed");

    @Override
    public List<Violation> evaluate(ProjectAST project) {
        return project.compilationUnits().stream()
                .flatMap(unit -> unit.findAll(ClassOrInterfaceDeclaration.class).stream())
                .filter(this::isRestController)
                .flatMap(controller -> controller.getMethods().stream().filter(this::isEndpoint).filter(method -> !isSecured(method))
                        .map(method -> violation(method)))
                .toList();
    }

    private boolean isRestController(ClassOrInterfaceDeclaration declaration) {
        return declaration.getAnnotations().stream().map(this::simpleName).anyMatch("RestController"::equals);
    }

    private boolean isEndpoint(MethodDeclaration method) {
        return method.getAnnotations().stream().map(this::simpleName).anyMatch(REQUEST_MAPPING_ANNOTATIONS::contains);
    }

    private boolean isSecured(MethodDeclaration method) {
        return method.getAnnotations().stream().map(this::simpleName).anyMatch(SECURITY_ANNOTATIONS::contains);
    }

    private String simpleName(AnnotationExpr annotation) {
        return annotation.getName().getIdentifier();
    }

    private Violation violation(MethodDeclaration method) {
        String file = method.findCompilationUnit().flatMap(unit -> unit.getStorage().map(storage -> storage.getPath().toString())).orElse("unknown");
        return new Violation("SecurityAnalyzerRule", "REST endpoint '" + method.getNameAsString()
                + "' has no @PreAuthorize or @RolesAllowed authorization annotation.", file,
                method.getBegin().map(position -> position.line).orElse(1));
    }
}
