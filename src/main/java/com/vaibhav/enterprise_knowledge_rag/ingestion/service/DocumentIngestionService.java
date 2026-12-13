package com.vaibhav.enterprise_knowledge_rag.ingestion.service;

import com.vaibhav.enterprise_knowledge_rag.common.config.RagProperties;
import com.vaibhav.enterprise_knowledge_rag.common.enums.DocumentStatus;
import com.vaibhav.enterprise_knowledge_rag.common.exception.InvalidDocumentException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import com.vaibhav.enterprise_knowledge_rag.ingestion.entity.DocumentEntity;
import com.vaibhav.enterprise_knowledge_rag.ingestion.entity.IngestionResult;
import com.vaibhav.enterprise_knowledge_rag.ingestion.records.ImageAnalysisResult;
import com.vaibhav.enterprise_knowledge_rag.ingestion.records.ImageInput;
import com.vaibhav.enterprise_knowledge_rag.ingestion.visionAnalyzer.ImageAnalysisService;
import com.vaibhav.enterprise_knowledge_rag.ingestion.visionAnalyzer.PdfPageImageExtractor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
public class DocumentIngestionService {

    private final VectorStore vectorStore;
    private final DocumentEntityService documentEntityService;
    private final PdfPageImageExtractor pageImageExtractor;
    private final ImageAnalysisService imageAnalysisService;
    private final TokenTextSplitter textSplitter;
    private final RagProperties.Vision visionConfig;
    private final int batchSize;

    public DocumentIngestionService(
            VectorStore vectorStore,
            DocumentEntityService documentEntityService,
            PdfPageImageExtractor pageImageExtractor,
            ImageAnalysisService imageAnalysisService,
            RagProperties ragProperties
    ) {
        this.vectorStore = vectorStore;
        this.documentEntityService = documentEntityService;
        this.pageImageExtractor = pageImageExtractor;
        this.imageAnalysisService = imageAnalysisService;
        this.visionConfig = ragProperties.vision() != null
                ? ragProperties.vision()
                : new RagProperties.Vision(false, 50, 150, 25);

        RagProperties.Chunking cfg = ragProperties.chunking();
        this.batchSize = cfg.batchSize() > 0 ? cfg.batchSize() : 100;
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

        String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "unnamed";
        String lowerName = fileName.toLowerCase(Locale.ROOT);
        validateExtension(lowerName);

        byte[] fileBytes = readBytes(file);
        String sha256Hash = computeSha256(fileBytes);

        DocumentEntity document = resolveDocumentRecord(fileName, sha256Hash, fileBytes.length);
        if (document.getStatus() == DocumentStatus.COMPLETED) {
            log.info("Duplicate file skipped (already completed): file='{}', documentId={}",
                    fileName, document.getId());
            return new IngestionResult(
                    document.getId(),
                    fileName,
                    document.getPagesExtracted(),
                    document.getChunksStored(),
                    true
            );
        }

        UUID documentId = document.getId();
        try {
            List<Document> preparedPages = extractAndEnrichPages(fileBytes, fileName, lowerName, documentId);
            List<Document> splitChunks = textSplitter.apply(preparedPages);
            List<Document> enrichedChunks = buildEnrichedChunks(splitChunks, documentId, fileName);

            if (enrichedChunks.isEmpty()) {
                throw new InvalidDocumentException("No extractable text found in file: " + fileName);
            }

            storeInBatches(enrichedChunks, documentId, fileName);
            documentEntityService.markCompleted(documentId, preparedPages.size(), enrichedChunks.size());

            log.info("Completed ingestion: file='{}', documentId={}, pages={}, chunks={}",
                    fileName, documentId, preparedPages.size(), enrichedChunks.size());

            return new IngestionResult(
                    documentId,
                    fileName,
                    preparedPages.size(),
                    enrichedChunks.size(),
                    false
            );
        } catch (InvalidDocumentException ex) {
            documentEntityService.markFailed(documentId, ex.getMessage());
            throw ex;
        } catch (Exception ex) {
            documentEntityService.markFailed(documentId, ex.getMessage());
            throw new IllegalStateException("Ingestion failed for file '" + fileName + "': " + ex.getMessage(), ex);
        }
    }

    private List<Document> extractAndEnrichPages(
            byte[] fileBytes,
            String fileName,
            String lowerName,
            UUID documentId
    ) {
        if (!lowerName.endsWith(".pdf")) {
            String cleaned = pageImageExtractor.cleanText(new String(fileBytes, StandardCharsets.UTF_8));
            if (cleaned.isEmpty()) {
                return List.of();
            }
            Map<String, Object> meta = new HashMap<>();
            meta.put("page_number", 1);
            meta.put("content_type", "text");
            return List.of(new Document(cleaned, meta));
        }

        ByteArrayResource resource = new ByteArrayResource(fileBytes) {
            @Override
            public String getFilename() {
                return fileName;
            }
        };
        PdfDocumentReaderConfig config = PdfDocumentReaderConfig.builder()
                .withPagesPerDocument(1)
                .build();
        List<Document> rawPages = new PagePdfDocumentReader(resource, config).get();

        List<String> cleanedPageTexts = new ArrayList<>(rawPages.size());
        List<Integer> pageNumbers = new ArrayList<>(rawPages.size());
        List<Integer> pagesToRender = new ArrayList<>();

        for (int i = 0; i < rawPages.size(); i++) {
            int pageNumber = extractPageNumber(rawPages.get(i), i + 1);
            String cleaned = pageImageExtractor.cleanText(rawPages.get(i).getText());
            pageNumbers.add(pageNumber);
            cleanedPageTexts.add(cleaned);

            if (pageImageExtractor.shouldRenderPage(cleaned, pagesToRender.size())) {
                pagesToRender.add(pageNumber);
            }
        }

        Map<Integer, byte[]> renderedPngs = pagesToRender.isEmpty()
                ? Map.of()
                : pageImageExtractor.renderPagesAsPng(fileBytes, pagesToRender);

        Map<Integer, ImageAnalysisResult> visionResults = new HashMap<>();
        for (Map.Entry<Integer, byte[]> entry : renderedPngs.entrySet()) {
            int pageNumber = entry.getKey();
            ImageAnalysisResult result = imageAnalysisService.analyze(
                    new ImageInput(documentId, pageNumber, entry.getValue(), "image/png")
            );
            if (result != null && result.description() != null && !result.description().isBlank()) {
                visionResults.put(pageNumber, result);
            }
        }

        List<Document> enrichedPages = new ArrayList<>();
        for (int i = 0; i < rawPages.size(); i++) {
            int pageNumber = pageNumbers.get(i);
            String cleanedText = cleanedPageTexts.get(i);
            ImageAnalysisResult vision = visionResults.get(pageNumber);

            String finalText = cleanedText;
            String contentType = "text";
            Map<String, Object> meta = new HashMap<>(rawPages.get(i).getMetadata());
            meta.put("page_number", pageNumber);

            if (vision != null) {
                contentType = cleanedText.isBlank() ? "image_summary" : "text+image_summary";
                finalText = cleanedText.isBlank()
                        ? vision.description()
                        : cleanedText + " [Visual Summary]: " + vision.description();
                if (vision.storageUri() != null && !vision.storageUri().isBlank()) {
                    meta.put("image_uri", vision.storageUri());
                }
            }

            meta.put("content_type", contentType);
            if (!finalText.isBlank()) {
                enrichedPages.add(new Document(finalText, meta));
            }
        }

        return enrichedPages;
    }

    private List<Document> buildEnrichedChunks(List<Document> splitChunks, UUID documentId, String fileName) {
        List<Document> enriched = new ArrayList<>();
        int index = 0;
        for (Document chunk : splitChunks) {
            if (chunk.getText() == null || chunk.getText().isBlank()) {
                continue;
            }
            String cleanedText = chunk.getText().replaceAll("\\s+", " ").trim();
            if (cleanedText.isEmpty()) {
                continue;
            }
            Map<String, Object> metadata = new HashMap<>(chunk.getMetadata());
            metadata.put("document_id", documentId.toString());
            metadata.put("file_name", fileName);
            metadata.put("chunk_index", index++);
            metadata.putIfAbsent("page_number", 1);
            metadata.putIfAbsent("content_type", "text");

            enriched.add(new Document(cleanedText, metadata));
        }
        return enriched;
    }

    private void storeInBatches(List<Document> chunks, UUID documentId, String fileName) {
        int total = chunks.size();
        for (int start = 0; start < total; start += batchSize) {
            int end = Math.min(start + batchSize, total);
            List<Document> batch = chunks.subList(start, end);
            vectorStore.add(batch);
            log.debug("Stored batch [{}-{}] of {} chunks for documentId={} ({})",
                    start, end, total, documentId, fileName);
        }
    }

    private int extractPageNumber(Document pageDoc, int fallbackPage) {
        Object rawPage = pageDoc.getMetadata().get("page_number");
        if (rawPage instanceof Number num) {
            return num.intValue();
        }
        if (rawPage != null) {
            try {
                return Integer.parseInt(rawPage.toString());
            } catch (NumberFormatException ignored) {
                // Fall through
            }
        }
        return fallbackPage;
    }

    private DocumentEntity resolveDocumentRecord(String fileName, String sha256Hash, long fileSizeBytes) {
        Optional<DocumentEntity> existingOpt = documentEntityService.findBySha256Hash(sha256Hash);
        if (existingOpt.isEmpty()) {
            return documentEntityService.createProcessingDocument(fileName, sha256Hash, fileSizeBytes);
        }

        DocumentEntity existing = existingOpt.get();
        return switch (existing.getStatus()) {
            case COMPLETED -> existing;
            case PROCESSING -> throw new InvalidDocumentException(
                    "Document is currently being processed: " + fileName);
            case FAILED -> documentEntityService.prepareRetry(existing, fileName, fileSizeBytes);
        };
    }

    private void validateExtension(String lowerName) {
        if (!lowerName.endsWith(".pdf") && !lowerName.endsWith(".txt") && !lowerName.endsWith(".md")) {
            throw new InvalidDocumentException("Unsupported file type. Only .pdf, .txt, and .md are supported");
        }
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new InvalidDocumentException("Failed to read uploaded file: " + ex.getMessage());
        }
    }

    private String computeSha256(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(data);
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }

}