package com.vaibhav.enterprise_knowledge_rag.common.records;

import java.util.List;

public record AskResponse(
        String answer,
        List<CitationDto> citations
) {}