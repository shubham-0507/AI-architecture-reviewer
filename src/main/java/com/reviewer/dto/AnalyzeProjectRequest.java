package com.reviewer.dto;

import jakarta.validation.constraints.NotBlank;

public record AnalyzeProjectRequest(@NotBlank(message = "source is required") String source) {
}
