package com.tis.tenderintelligence.service;

import com.tis.tenderintelligence.model.NormalizedDocument;
import com.tis.tenderintelligence.model.NormalizedTextBlock;
import com.tis.tenderintelligence.model.ParsedDocument;
import com.tis.tenderintelligence.model.ParsedPage;
import com.tis.tenderintelligence.model.ParsedTextBlock;
import com.tis.tenderintelligence.model.SourceLocation;
import com.tis.tenderintelligence.normalizer.UnitNormalizer;
import com.tis.tenderintelligence.normalizer.WhitespaceNormalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class TextNormalizationService {

    private static final Logger log = LoggerFactory.getLogger(TextNormalizationService.class);

    private final WhitespaceNormalizer whitespaceNormalizer;
    private final UnitNormalizer unitNormalizer;

    public TextNormalizationService(
            WhitespaceNormalizer whitespaceNormalizer,
            UnitNormalizer unitNormalizer) {
        this.whitespaceNormalizer = whitespaceNormalizer;
        this.unitNormalizer = unitNormalizer;
    }

    public NormalizedDocument normalize(ParsedDocument parsedDocument) {
        if (parsedDocument == null) {
            throw new IllegalArgumentException("ParsedDocument must not be null");
        }

        Set<Integer> ocrPages = extractOcrPageNumbers(parsedDocument.pages());
        List<ParsedTextBlock> rawBlocks = parsedDocument.content() == null
                ? List.of()
                : parsedDocument.content();

        List<NormalizedTextBlock> normalizedBlocks = new ArrayList<>(rawBlocks.size());
        for (ParsedTextBlock block : rawBlocks) {
            if (block == null) {
                continue;
            }
            String originalText = block.text() == null ? "" : block.text();
            String normalizedText = normalizeText(originalText);
            SourceLocation source = block.source();
            boolean ocrApplied = isOcrBlock(source, ocrPages);
            normalizedBlocks.add(new NormalizedTextBlock(originalText, normalizedText, source, ocrApplied));
        }

        List<String> safeWarnings = parsedDocument.warnings() == null
                ? List.of()
                : List.copyOf(parsedDocument.warnings());

        log.info("Normalized document format={} status={} blocks={} warnings={}",
                parsedDocument.documentFormat(),
                parsedDocument.parsingStatus(),
                normalizedBlocks.size(),
                safeWarnings.size());

        return new NormalizedDocument(
                parsedDocument.documentName(),
                parsedDocument.documentFormat(),
                parsedDocument.parsingStatus(),
                List.copyOf(normalizedBlocks),
                safeWarnings
        );
    }

    private String normalizeText(String rawText) {
        if (rawText.isEmpty()) {
            return "";
        }
        String step1 = whitespaceNormalizer.normalize(rawText);
        String step2 = unitNormalizer.normalize(step1);
        return whitespaceNormalizer.normalize(step2);
    }

    private Set<Integer> extractOcrPageNumbers(List<ParsedPage> pages) {
        if (pages == null || pages.isEmpty()) {
            return Set.of();
        }
        return pages.stream()
                .filter(page -> page != null && page.ocrApplied())
                .map(ParsedPage::pageNumber)
                .collect(Collectors.toSet());
    }

    private boolean isOcrBlock(SourceLocation source, Set<Integer> ocrPages) {
        return source != null
                && source.pageNumber() != null
                && ocrPages.contains(source.pageNumber());
    }
}
