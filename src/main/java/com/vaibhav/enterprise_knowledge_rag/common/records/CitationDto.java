package com.vaibhav.enterprise_knowledge_rag.common.records;

public record CitationDto(
        String fileName,
        Object pageNumber,
        Object chunkIndex,
        Double score,
        String snippet
) {}