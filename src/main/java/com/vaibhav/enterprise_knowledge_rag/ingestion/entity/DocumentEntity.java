package com.vaibhav.enterprise_knowledge_rag.ingestion.entity;

import com.vaibhav.enterprise_knowledge_rag.common.enums.DocumentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.checkerframework.checker.nonempty.qual.NonEmpty;
import org.hibernate.annotations.DynamicUpdate;

import java.time.Instant;
import java.util.UUID;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@DynamicUpdate
@Table(name = "documents")
public class DocumentEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "sha256_hash", nullable = false, unique = true, length = 64)
    private String sha256Hash;

    @Column(name = "file_size_bytes", nullable = false)
    private long fileSizeBytes;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private DocumentStatus status;

    @Column(name = "pages_extracted", nullable = false)
    private int pagesExtracted;

    @Column(name = "chunks_stored", nullable = false)
    private int chunksStored;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public DocumentEntity(UUID id, String fileName, String sha256Hash, long fileSizeBytes) {
        Instant now = Instant.now();
        this.id = id != null ? id : UUID.randomUUID();
        this.fileName = fileName;
        this.sha256Hash = sha256Hash;
        this.fileSizeBytes = fileSizeBytes;
        this.status = DocumentStatus.PROCESSING;
        this.pagesExtracted = 0;
        this.chunksStored = 0;
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void markCompleted(int pagesExtracted, int chunksStored) {
        this.pagesExtracted = pagesExtracted;
        this.chunksStored = chunksStored;
        this.status = DocumentStatus.COMPLETED;
        this.errorMessage = null;
    }

    public void markFailed(String errorMessage) {
        this.status = DocumentStatus.FAILED;
        this.errorMessage = truncateError(errorMessage);
    }
    private String truncateError(String msg) {
        if (msg == null || msg.isBlank()) {
            return "Unknown ingestion error";
        }
        return msg.length() > 2000 ? msg.substring(0, 2000) + "..." : msg;
    }

}