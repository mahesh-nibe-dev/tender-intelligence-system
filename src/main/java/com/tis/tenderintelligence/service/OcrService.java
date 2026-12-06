package com.tis.tenderintelligence.service;

import java.awt.image.BufferedImage;

public interface OcrService {

    boolean isAvailable();

    String recognizeText(BufferedImage image);
}
