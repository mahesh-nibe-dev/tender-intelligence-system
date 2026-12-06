package com.tis.tenderintelligence;

import com.tis.tenderintelligence.parser.OcrEngine;
import com.tis.tenderintelligence.service.OcrService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ArchitectureBoundariesTest {

    private static final Path MAIN_ROOT = Path.of("src/main/java/com/tis/tenderintelligence");
    private static final Pattern IMPORT_PATTERN =
            Pattern.compile("^import\\s+(?:static\\s+)?com\\.tis\\.tenderintelligence\\.([^.;]+)\\.");

    @Test
    void subPackagesHaveNoCircularDependenciesAndParserDoesNotDependOnService() throws IOException {
        Map<String, Set<String>> graph = new HashMap<>();

        List<Path> sourceFiles;
        try (var stream = Files.walk(MAIN_ROOT)) {
            sourceFiles = stream.filter(path -> path.toString().endsWith(".java")).toList();
        }

        for (Path file : sourceFiles) {
            Path relative = MAIN_ROOT.relativize(file.getParent());
            String sourcePackage = relative.toString().isEmpty() ? "<root>" : relative.getName(0).toString();
            graph.computeIfAbsent(sourcePackage, ignored -> new HashSet<>());

            for (String line : Files.readAllLines(file)) {
                Matcher matcher = IMPORT_PATTERN.matcher(line.trim());
                if (matcher.find()) {
                    String targetPackage = matcher.group(1);
                    if (!targetPackage.equals(sourcePackage)) {
                        graph.get(sourcePackage).add(targetPackage);
                    }
                }
            }
        }

        assertThat(graph.getOrDefault("parser", Set.of())).doesNotContain("service");
        assertThat(OcrEngine.class).isAssignableFrom(OcrService.class);

        Set<String> visited = new HashSet<>();
        Set<String> visiting = new HashSet<>();
        for (String pkg : graph.keySet()) {
            assertThat(hasCycle(pkg, graph, visiting, visited))
                    .as("Package %s must not participate in a dependency cycle: %s", pkg, graph)
                    .isFalse();
        }
    }

    private boolean hasCycle(
            String node,
            Map<String, Set<String>> graph,
            Set<String> visiting,
            Set<String> visited) {
        if (visited.contains(node)) {
            return false;
        }
        if (!visiting.add(node)) {
            return true;
        }
        for (String neighbor : graph.getOrDefault(node, Set.of())) {
            if (hasCycle(neighbor, graph, visiting, visited)) {
                return true;
            }
        }
        visiting.remove(node);
        visited.add(node);
        return false;
    }
}
