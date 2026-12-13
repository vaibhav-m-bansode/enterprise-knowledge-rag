package com.vaibhav.enterprise_knowledge_rag.ingestion.visionAnalyzer;

import com.vaibhav.enterprise_knowledge_rag.common.config.RagProperties;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class PdfPageImageExtractor {

    private final RagProperties.Vision visionConfig;

    public PdfPageImageExtractor(RagProperties ragProperties) {
        this.visionConfig = ragProperties.vision() != null
                ? ragProperties.vision()
                : new RagProperties.Vision(false, 50, 150, 25);
    }

    public String cleanText(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return "";
        }
        String dehyphenated = rawText.replaceAll("([A-Za-z])\\s*-\\s*\\r?\\n\\s*([A-Za-z])", "$1$2");
        return dehyphenated.replaceAll("\\s+", " ").trim();
    }

    public boolean shouldRenderPage(String cleanedText, int visionPagesUsed) {
        if (!visionConfig.enabled()) {
            return false;
        }
        if (visionPagesUsed >= visionConfig.maxPagesPerDocument()) {
            return false;
        }
        return cleanedText.length() < visionConfig.minTextCharsThreshold();
    }

    public Map<Integer, byte[]> renderPagesAsPng(byte[] pdfBytes, List<Integer> oneBasedPageNumbers) {
        Map<Integer, byte[]> renderedPages = new LinkedHashMap<>();
        if (oneBasedPageNumbers == null || oneBasedPageNumbers.isEmpty()) {
            return renderedPages;
        }

        try (PDDocument pdf = Loader.loadPDF(pdfBytes)) {
            PDFRenderer renderer = new PDFRenderer(pdf);
            int totalPages = pdf.getNumberOfPages();

            for (int pageNumber : oneBasedPageNumbers) {
                int pageIndex = pageNumber - 1;
                if (pageIndex < 0 || pageIndex >= totalPages) {
                    continue;
                }
                try {
                    BufferedImage image = renderer.renderImageWithDPI(
                            pageIndex,
                            visionConfig.dpi(),
                            ImageType.RGB
                    );
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    ImageIO.write(image, "png", baos);
                    renderedPages.put(pageNumber, baos.toByteArray());
                } catch (IOException ex) {
                    log.warn("Failed to render PDF page {} as PNG: {}", pageNumber, ex.getMessage());
                }
            }
        } catch (IOException ex) {
            log.warn("Failed to open PDF for page image rendering: {}", ex.getMessage());
        }

        return renderedPages;
    }
}