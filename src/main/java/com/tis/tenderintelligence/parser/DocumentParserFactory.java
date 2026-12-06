package com.tis.tenderintelligence.parser;

import com.tis.tenderintelligence.exception.UnsupportedFileTypeException;
import com.tis.tenderintelligence.model.DocumentFormat;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DocumentParserFactory {

    private final List<DocumentParser> parsers;

    public DocumentParserFactory(List<DocumentParser> parsers) {
        this.parsers = List.copyOf(parsers);
    }

    public DocumentParser getParser(DocumentFormat format) {
        if (format == null) {
            throw new UnsupportedFileTypeException("Document format must not be null");
        }
        return parsers.stream()
                .filter(parser -> parser.supports(format))
                .findFirst()
                .orElseThrow(() -> new UnsupportedFileTypeException(
                        "No parser registered for document format: " + format));
    }
}
