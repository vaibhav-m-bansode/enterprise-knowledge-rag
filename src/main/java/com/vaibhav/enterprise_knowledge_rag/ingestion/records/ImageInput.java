package com.vaibhav.enterprise_knowledge_rag.ingestion.records;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record ImageInput(
        UUID documentId,
        int pageNumber,
        byte[] imageBytes,
        String mimeType
) {}