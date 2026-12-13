package com.vaibhav.enterprise_knowledge_rag.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rag")
public record RagProperties(Chunking chunking, Retrieval retrieval) {

    public record Chunking(
            int chunkSize,
            int minChunkSizeChars,
            int minChunkLengthToEmbed,
            int maxNumChunks
    ) {}

    public record Retrieval(
            int topK,
            double similarityThreshold
    ) {}
}