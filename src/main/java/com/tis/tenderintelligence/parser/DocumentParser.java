package com.tis.tenderintelligence.parser;

import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.model.ParsedDocument;
import java.nio.file.Path;

public interface DocumentParser {

    boolean supports(DocumentFormat format);

    ParsedDocument parse(Path documentPath, String originalFilename);
}
