package com.vaibhav.enterprise_knowledge_rag.ingestion.service;

import com.vaibhav.enterprise_knowledge_rag.common.config.RagProperties;
import com.vaibhav.enterprise_knowledge_rag.common.exception.InvalidDocumentException;
import com.vaibhav.enterprise_knowledge_rag.common.records.IngestionResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Slf4j
@Service
public class DocumentIngestionService {

    private final VectorStore vectorStore;
    private final TokenTextSplitter textSplitter;

    public DocumentIngestionService(VectorStore vectorStore, RagProperties ragProperties) {
        this.vectorStore = vectorStore;
        RagProperties.Chunking cfg = ragProperties.chunking();
        this.textSplitter = TokenTextSplitter.builder()
                .withChunkSize(cfg.chunkSize())
                .withMinChunkSizeChars(cfg.minChunkSizeChars())
                .withMinChunkLengthToEmbed(cfg.minChunkLengthToEmbed())
                .withMaxNumChunks(cfg.maxNumChunks())
                .withKeepSeparator(true)
                .build();
    }

    public IngestionResult ingest(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidDocumentException("Uploaded file must not be empty");
        }

        String originalFilename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "unnamed";
        String lowerName = originalFilename.toLowerCase(Locale.ROOT);

        List<Document> rawDocuments = extractRawDocuments(file, lowerName);
        List<Document> splitChunks = textSplitter.apply(rawDocuments);

        List<Document> enrichedChunks = new ArrayList<>();
        int chunkIndex = 0;
        for (Document chunk : splitChunks) {
            String text = chunk.getText().replaceAll("\\s+", " ").trim();
            if (text.isBlank()) {
                continue;
            }
            Map<String, Object> metadata = new HashMap<>(chunk.getMetadata());
            metadata.put("file_name", originalFilename);
            metadata.put("chunk_index", chunkIndex++);
            metadata.putIfAbsent("page_number", 1);

            enrichedChunks.add(new Document(text.trim(), metadata));
        }

        if (enrichedChunks.isEmpty()) {
            throw new InvalidDocumentException("No extractable text found in file: " + originalFilename);
        }

        vectorStore.add(enrichedChunks);
        log.info("Ingested file='{}' into {} vector chunks", originalFilename, enrichedChunks.size());

        return new IngestionResult(originalFilename, rawDocuments.size(), enrichedChunks.size());
    }

    private List<Document> extractRawDocuments(MultipartFile file, String lowerName) {
        if (lowerName.endsWith(".pdf")) {
            PdfDocumentReaderConfig config = PdfDocumentReaderConfig.builder()
                    .withPagesPerDocument(1)
                    .build();
            PagePdfDocumentReader reader = new PagePdfDocumentReader(file.getResource(), config);
            return reader.get();
        }
        if (lowerName.endsWith(".txt") || lowerName.endsWith(".md")) {
            try {
                String content = new String(file.getBytes(), StandardCharsets.UTF_8);
                return List.of(new Document(content, Map.of("page_number", 1)));
            } catch (IOException e) {
                throw new InvalidDocumentException("Failed to read text file: " + e.getMessage());
            }
        }
        throw new InvalidDocumentException("Unsupported file type. Only .pdf, .txt, and .md are supported");
    }


}