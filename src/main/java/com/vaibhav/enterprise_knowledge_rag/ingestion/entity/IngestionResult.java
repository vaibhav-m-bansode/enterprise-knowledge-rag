package com.vaibhav.enterprise_knowledge_rag.ingestion.entity;

import java.util.UUID;

public record IngestionResult(
        UUID documentId,
        String fileName,
        int pagesExtracted,
        int chunksStored,
        boolean duplicate
) {}