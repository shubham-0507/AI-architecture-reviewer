package com.reviewer.parser;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.symbolsolver.JavaSymbolSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.CombinedTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.JavaParserTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.ReflectionTypeSolver;
import com.reviewer.domain.ProjectAST;
import com.reviewer.dto.ProjectMetadata;
import com.reviewer.exception.InvalidProjectPathException;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@Service
public class JavaParserService {

    /**
     * ParserConfiguration and JavaParserTypeSolver are invocation-local in this service, so no solver is retained
     * after analysis returns. This barrier asks the JVM to finalize those now-unreachable objects before a cloned
     * Windows working tree is removed.
     */
    public void releaseFileSystemResources() {
        System.gc();
        System.runFinalization();
        try {
            Thread.sleep(100);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    public ProjectAST parseProject(String projectPath) {
        Path requestedPath = validateProjectPath(projectPath);
        Path sourceRoot = locateSourceRoot(requestedPath);
        JavaParser parser = new JavaParser(createConfiguration(sourceRoot));

        List<CompilationUnit> compilationUnits = findJavaFiles(sourceRoot).stream()
                .map(file -> parseCompilationUnit(parser, file))
                .toList();

        return new ProjectAST(sourceRoot, compilationUnits, calculateMetadata(compilationUnits));
    }

    private CompilationUnit parseCompilationUnit(JavaParser parser, Path file) {
        try {
            return parser.parse(file).getResult()
                    .orElseThrow(() -> new InvalidProjectPathException("Unable to parse Java source file: " + file));
        } catch (IOException exception) {
            throw new InvalidProjectPathException("Unable to read Java source file: " + file);
        }
    }

    private Path validateProjectPath(String projectPath) {
        try {
            Path path = Path.of(projectPath).toAbsolutePath().normalize();
            if (!Files.isDirectory(path)) {
                throw new InvalidProjectPathException("projectPath must be an existing directory: " + path);
            }
            return path;
        } catch (java.nio.file.InvalidPathException exception) {
            throw new InvalidProjectPathException("projectPath is not a valid filesystem path");
        }
    }

    private Path locateSourceRoot(Path requestedPath) {
        Path conventionalSourceRoot = requestedPath.resolve("src").resolve("main").resolve("java");
        return Files.isDirectory(conventionalSourceRoot) ? conventionalSourceRoot : requestedPath;
    }

    private ParserConfiguration createConfiguration(Path sourceRoot) {
        CombinedTypeSolver typeSolver = new CombinedTypeSolver();
        typeSolver.add(new ReflectionTypeSolver());
        typeSolver.add(new JavaParserTypeSolver(sourceRoot));

        return new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21)
                .setSymbolResolver(new JavaSymbolSolver(typeSolver));
    }

    private List<Path> findJavaFiles(Path sourceRoot) {
        try (Stream<Path> paths = Files.walk(sourceRoot)) {
            return paths.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .sorted(Comparator.naturalOrder())
                    .toList();
        } catch (IOException exception) {
            throw new InvalidProjectPathException("Unable to read project directory: " + sourceRoot);
        }
    }

    private ProjectMetadata calculateMetadata(List<CompilationUnit> compilationUnits) {
        int totalClasses = compilationUnits.stream().mapToInt(unit -> unit.findAll(com.github.javaparser.ast.body.ClassOrInterfaceDeclaration.class).size()).sum();
        int totalMethods = compilationUnits.stream().mapToInt(unit -> unit.findAll(com.github.javaparser.ast.body.MethodDeclaration.class).size()).sum();
        int totalLines = compilationUnits.stream()
                .map(CompilationUnit::getRange)
                .flatMap(java.util.Optional::stream)
                .mapToInt(range -> range.end.line)
                .sum();
        return new ProjectMetadata(totalClasses, totalMethods, compilationUnits.size(), totalLines);
    }
}
