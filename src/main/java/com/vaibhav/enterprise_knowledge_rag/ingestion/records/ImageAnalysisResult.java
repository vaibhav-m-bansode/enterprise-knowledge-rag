package com.vaibhav.enterprise_knowledge_rag.ingestion.records;

public record ImageAnalysisResult(
        String description,
        String storageUri // null for now; populated when object storage is added later
) {}