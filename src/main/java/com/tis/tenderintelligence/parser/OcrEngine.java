package com.tis.tenderintelligence.parser;

import java.awt.image.BufferedImage;

/**
 * Low-level OCR engine abstraction consumed by parsers without depending on the service layer.
 */
public interface OcrEngine {

    boolean isAvailable();

    String recognizeText(BufferedImage image);
}
