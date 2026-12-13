package com.vaibhav.enterprise_knowledge_rag.ingestion.repository;

import com.vaibhav.enterprise_knowledge_rag.ingestion.entity.DocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DocumentEntityRepository extends JpaRepository<DocumentEntity, UUID> {
    Optional<DocumentEntity> findBySha256Hash(String sha256Hash);
}