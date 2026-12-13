package com.vaibhav.enterprise_knowledge_rag.ingestion.controller;

import com.vaibhav.enterprise_knowledge_rag.ingestion.entity.IngestionResult;
import com.vaibhav.enterprise_knowledge_rag.ingestion.service.DocumentIngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/rag/documents")
public class DocumentIngestionController {

    private final DocumentIngestionService ingestionService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<IngestionResult> upload(@RequestParam("file") MultipartFile file) {
        IngestionResult result = ingestionService.ingest(file);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }
}