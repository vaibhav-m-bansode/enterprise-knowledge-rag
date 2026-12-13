package com.vaibhav.enterprise_knowledge_rag.ingestion.service;

import java.util.Optional;
import java.util.UUID;

import com.vaibhav.enterprise_knowledge_rag.ingestion.entity.DocumentEntity;
import com.vaibhav.enterprise_knowledge_rag.ingestion.repository.DocumentEntityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DocumentEntityService {

    private final DocumentEntityRepository DocumentEntityRepository;

    public DocumentEntityService(DocumentEntityRepository DocumentEntityRepository) {
        this.DocumentEntityRepository = DocumentEntityRepository;
    }

    @Transactional(readOnly = true)
    public Optional<DocumentEntity> findBySha256Hash(String sha256Hash) {
        return DocumentEntityRepository.findBySha256Hash(sha256Hash);
    }

    @Transactional
    public DocumentEntity createProcessingDocument(String fileName, String sha256Hash, long fileSizeBytes) {
        DocumentEntity entity = new DocumentEntity(UUID.randomUUID(), fileName, sha256Hash, fileSizeBytes);
        return DocumentEntityRepository.save(entity);
    }

    @Transactional
    public DocumentEntity prepareRetry(DocumentEntity previousFailed, String fileName, long fileSizeBytes) {
        // Remove the prior failed record so the unique sha256_hash can be reused cleanly
        // with a new document UUID (and re-ingested from scratch).
        DocumentEntityRepository.delete(previousFailed);
        DocumentEntityRepository.flush();

        DocumentEntity freshEntity = new DocumentEntity(
                UUID.randomUUID(),
                fileName,
                previousFailed.getSha256Hash(),
                fileSizeBytes
        );
        return DocumentEntityRepository.save(freshEntity);
    }

    @Transactional
    public void markCompleted(UUID documentId, int pagesExtracted, int chunksStored) {
        DocumentEntity entity = DocumentEntityRepository.findById(documentId)
                .orElseThrow(() -> new IllegalStateException("Document not found: " + documentId));
        entity.markCompleted(pagesExtracted, chunksStored);
        DocumentEntityRepository.save(entity);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(UUID documentId, String errorMessage) {
        DocumentEntityRepository.findById(documentId).ifPresent(entity -> {
            entity.markFailed(errorMessage);
            DocumentEntityRepository.save(entity);
        });
    }
}