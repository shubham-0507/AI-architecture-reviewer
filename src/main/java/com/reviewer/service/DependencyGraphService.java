package com.reviewer.service;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.reviewer.domain.ProjectAST;
import com.reviewer.dto.DependencyEdge;
import com.reviewer.dto.DependencyGraph;
import com.reviewer.dto.DependencyNode;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class DependencyGraphService {

    public DependencyGraph build(ProjectAST project) {
        Map<String, DependencyNode> nodes = new LinkedHashMap<>();
        Set<DependencyEdge> edges = new LinkedHashSet<>();
        Map<String, String> knownClasses = collectKnownClasses(project, nodes);

        for (CompilationUnit unit : project.compilationUnits()) {
            for (ClassOrInterfaceDeclaration declaration : unit.findAll(ClassOrInterfaceDeclaration.class)) {
                String sourceId = qualifiedName(unit, declaration);
                for (String dependencyName : dependenciesOf(declaration)) {
                    String targetId = knownClasses.getOrDefault(dependencyName, externalId(unit, dependencyName));
                    nodes.computeIfAbsent(targetId, ignored -> new DependencyNode(targetId, dependencyName,
                            classify(dependencyName), !knownClasses.containsKey(dependencyName)));
                    edges.add(new DependencyEdge(sourceId + "->" + targetId, sourceId, targetId, "injects/imports"));
                }
            }
        }

        return new DependencyGraph(nodes.values().stream().sorted(Comparator.comparing(DependencyNode::id)).toList(),
                edges.stream().sorted(Comparator.comparing(DependencyEdge::id)).toList());
    }

    private Map<String, String> collectKnownClasses(ProjectAST project, Map<String, DependencyNode> nodes) {
        Map<String, String> knownClasses = new LinkedHashMap<>();
        for (CompilationUnit unit : project.compilationUnits()) {
            for (ClassOrInterfaceDeclaration declaration : unit.findAll(ClassOrInterfaceDeclaration.class)) {
                String id = qualifiedName(unit, declaration);
                knownClasses.putIfAbsent(declaration.getNameAsString(), id);
                nodes.putIfAbsent(id, new DependencyNode(id, declaration.getNameAsString(),
                        classify(declaration.getNameAsString()), false));
            }
        }
        return knownClasses;
    }

    private Set<String> dependenciesOf(ClassOrInterfaceDeclaration declaration) {
        Set<String> dependencies = new LinkedHashSet<>();
        declaration.getFields().forEach(field -> addType(field.getElementType(), dependencies));
        declaration.getConstructors().forEach(constructor -> addConstructorDependencies(constructor, dependencies));
        declaration.findAll(ClassOrInterfaceType.class).forEach(type -> addType(type, dependencies));
        dependencies.remove(declaration.getNameAsString());
        return dependencies;
    }

    private void addConstructorDependencies(ConstructorDeclaration constructor, Set<String> dependencies) {
        constructor.getParameters().forEach(parameter -> addType(parameter.getType(), dependencies));
    }

    private void addType(com.github.javaparser.ast.type.Type type, Set<String> dependencies) {
        if (type.isClassOrInterfaceType()) {
            dependencies.add(type.asClassOrInterfaceType().getNameAsString());
            type.asClassOrInterfaceType().getTypeArguments().ifPresent(arguments -> arguments.forEach(argument -> addType(argument, dependencies)));
        }
    }

    private String qualifiedName(CompilationUnit unit, ClassOrInterfaceDeclaration declaration) {
        String packageName = unit.getPackageDeclaration().map(packageDeclaration -> packageDeclaration.getNameAsString()).orElse("default");
        return packageName + "." + declaration.getNameAsString();
    }

    private String externalId(CompilationUnit unit, String simpleName) {
        return unit.getImports().stream()
                .filter(importDeclaration -> !importDeclaration.isAsterisk())
                .map(importDeclaration -> importDeclaration.getNameAsString())
                .filter(importName -> importName.endsWith("." + simpleName))
                .findFirst()
                .orElse("external." + simpleName);
    }

    private String classify(String className) {
        if (className.endsWith("Controller")) return "controller";
        if (className.endsWith("Service")) return "service";
        if (className.endsWith("Repository")) return "repository";
        if (className.endsWith("Entity")) return "entity";
        return "class";
    }
}
