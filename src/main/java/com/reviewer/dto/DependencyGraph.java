package com.reviewer.dto;

import java.util.List;

public record DependencyGraph(List<DependencyNode> nodes, List<DependencyEdge> edges) {
}
