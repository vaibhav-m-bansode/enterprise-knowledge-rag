package com.vaibhav.enterprise_knowledge_rag.common.records;

public record IngestionResult(String fileName, int pagesExtracted, int chunksStored) {}