package com.vaibhav.enterprise_knowledge_rag.common.records;

import jakarta.validation.constraints.NotBlank;

public record AskRequest(
        @NotBlank(message = "Question must not be blank") String question
) {}