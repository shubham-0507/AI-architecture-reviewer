package com.reviewer.dto;

public record Violation(String ruleName, String description, String fileName, int lineNumber) {
}
