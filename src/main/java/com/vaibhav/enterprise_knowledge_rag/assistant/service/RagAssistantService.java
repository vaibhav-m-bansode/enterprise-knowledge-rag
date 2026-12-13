package com.vaibhav.enterprise_knowledge_rag.assistant.service;

import com.vaibhav.enterprise_knowledge_rag.common.config.RagProperties;
import com.vaibhav.enterprise_knowledge_rag.common.records.AskResponse;
import com.vaibhav.enterprise_knowledge_rag.common.records.CitationDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class RagAssistantService {

    private static final String SYSTEM_PROMPT = """
        You are a document-grounded assistant.
        Answer the user's question directly using the provided context passages.
        Synthesize information across chunks when helpful, and cite the source file name and page number.
        Only say "I could not find enough information in the uploaded documents to answer this question." if the provided passages contain no relevant facts to answer the question.
        Do not invent facts that are not supported by the context.
        """;

    private final VectorStore vectorStore;
    private final ChatClient chatClient;
    private final RagProperties.Retrieval retrievalConfig;

    public RagAssistantService(
            VectorStore vectorStore,
            ChatClient.Builder chatClientBuilder,
            RagProperties ragProperties
    ) {
        this.vectorStore = vectorStore;
        this.chatClient = chatClientBuilder.defaultSystem(SYSTEM_PROMPT).build();
        this.retrievalConfig = ragProperties.retrieval();
    }

    public AskResponse ask(String question) {
        SearchRequest searchRequest = SearchRequest.builder()
                .query(question)
                .topK(retrievalConfig.topK())
                .similarityThreshold(retrievalConfig.similarityThreshold())
                .build();

        List<Document> matches = vectorStore.similaritySearch(searchRequest);
        log.info("matched Documents are {}",matches.size());
        if (matches.isEmpty()) {
            return new AskResponse(
                    "I could not find enough information in the uploaded documents to answer this question.",
                    List.of()
            );
        }

        String formattedContext = matches.stream()
                .map(this::formatContextBlock)
                .collect(Collectors.joining("\n\n---\n\n"));

        String userPrompt = """
                Context:
                %s

                Question:
                %s
                """.formatted(formattedContext, question);

        String answer = chatClient.prompt()
                .user(userPrompt)
                .call()
                .content();

        List<CitationDto> citations = matches.stream()
                .map(this::toCitation)
                .toList();

        return new AskResponse(answer, citations);
    }

    private String formatContextBlock(Document doc) {
        Map<String, Object> meta = doc.getMetadata();
        return """
            [Source: %s | Page: %s | Chunk: %s]
            %s
            """.formatted(
                meta.getOrDefault("file_name", "unknown"),
                meta.getOrDefault("page_number", 1),
                meta.getOrDefault("chunk_index", 0),
                doc.getText()
        ).trim();
    }

    private CitationDto toCitation(Document doc) {
        Map<String, Object> meta = doc.getMetadata();
        String text = doc.getText() != null ? doc.getText() : "";
        String snippet = text.length() > 180 ? text.substring(0, 180) + "..." : text;
        return new CitationDto(
                String.valueOf(meta.getOrDefault("file_name", "unknown")),
                meta.getOrDefault("page_number", 1),
                meta.getOrDefault("chunk_index", 0),
                doc.getScore(),
                snippet
        );
    }
}