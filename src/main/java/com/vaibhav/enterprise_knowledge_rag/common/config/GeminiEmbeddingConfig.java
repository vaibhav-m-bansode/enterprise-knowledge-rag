package com.vaibhav.enterprise_knowledge_rag.common.config;

import com.google.genai.Client;
import org.springframework.ai.google.genai.GoogleGenAiEmbeddingConnectionDetails;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GeminiEmbeddingConfig {

    @Bean
    public GoogleGenAiTextEmbeddingModel textEmbeddingModel(
            @Value("${spring.ai.google.genai.embedding.api-key:${spring.ai.google.genai.api-key}}") String apiKey,
            @Value("${app.rag.embedding-dimensions:768}") int dimensions
    ) {
        Client genaiClient = Client.builder().apiKey(apiKey).build();
        GoogleGenAiEmbeddingConnectionDetails googleGenAiEmbeddingConnectionDetails = GoogleGenAiEmbeddingConnectionDetails.builder()
                        .genAiClient(genaiClient)
                        .build();
        GoogleGenAiTextEmbeddingOptions options = GoogleGenAiTextEmbeddingOptions.builder()
                .model("gemini-embedding-001")
                .dimensions(dimensions)
                .build();
        return new GoogleGenAiTextEmbeddingModel(googleGenAiEmbeddingConnectionDetails, options);
    }
}