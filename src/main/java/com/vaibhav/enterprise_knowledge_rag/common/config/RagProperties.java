package com.vaibhav.enterprise_knowledge_rag.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rag")
public record RagProperties(Chunking chunking, Retrieval retrieval,Vision vision) {

    public record Chunking(
            int chunkSize,
            int minChunkSizeChars,
            int minChunkLengthToEmbed,
            int maxNumChunks,
            int batchSize
    ) {

    }

    public record Retrieval(
            int topK,
            double similarityThreshold
    ) {}
    public record Vision(
            boolean enabled,
            int minTextCharsThreshold,
            int dpi,
            int maxPagesPerDocument
    ) {}
}