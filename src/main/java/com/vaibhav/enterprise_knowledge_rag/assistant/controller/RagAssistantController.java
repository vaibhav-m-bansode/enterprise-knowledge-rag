package com.vaibhav.enterprise_knowledge_rag.assistant.controller;

import com.vaibhav.enterprise_knowledge_rag.assistant.service.RagAssistantService;
import com.vaibhav.enterprise_knowledge_rag.common.records.AskRequest;
import com.vaibhav.enterprise_knowledge_rag.common.records.AskResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/rag/ask")
public class RagAssistantController {

    private final RagAssistantService assistantService;



    @PostMapping
    public ResponseEntity<AskResponse> ask(@Valid @RequestBody AskRequest request) {
        return ResponseEntity.ok(assistantService.ask(request.question()));
    }
}