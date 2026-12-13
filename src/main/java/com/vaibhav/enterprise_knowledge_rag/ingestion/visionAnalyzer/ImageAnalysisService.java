package com.vaibhav.enterprise_knowledge_rag.ingestion.visionAnalyzer;

import com.vaibhav.enterprise_knowledge_rag.ingestion.records.ImageAnalysisResult;
import com.vaibhav.enterprise_knowledge_rag.ingestion.records.ImageInput;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeType;
import org.springframework.util.MimeTypeUtils;

@Slf4j
@Service
public class ImageAnalysisService {

    private static final String IMAGE_DESCRIPTION_PROMPT = """
            Analyze this document page or diagram image carefully.
            Extract all visible text, headings, table values, labels, and diagram relationships accurately.
            Present the output as concise, structured plain text suitable for semantic search and question answering.
            Do not invent details that are not visible in the image.
            """;

    private final ChatClient chatClient;

    public ImageAnalysisService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.clone().build();
    }

    public ImageAnalysisResult analyze(ImageInput input) {
        if (input == null || input.imageBytes() == null || input.imageBytes().length == 0) {
            return new ImageAnalysisResult("", null);
        }

        MimeType mimeType = input.mimeType() != null
                ? MimeTypeUtils.parseMimeType(input.mimeType())
                : MimeTypeUtils.IMAGE_PNG;

        ByteArrayResource imageResource = new ByteArrayResource(input.imageBytes());

        String description = chatClient.prompt()
                .user(u -> u.text(IMAGE_DESCRIPTION_PROMPT)
                        .media(mimeType, imageResource))
                .call()
                .content();

        String cleanedDescription = description != null ? description.trim() : "";
        log.info("Analyzed image for documentId={}, page={}, descriptionLength={}",
                input.documentId(), input.pageNumber(), cleanedDescription.length());

        // Future extension point: save input.imageBytes() via ImageStoragePort and populate storageUri {TODO}
        String storageUri = null;

        return new ImageAnalysisResult(cleanedDescription, storageUri);
    }
}