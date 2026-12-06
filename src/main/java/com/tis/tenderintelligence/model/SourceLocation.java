package com.tis.tenderintelligence.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SourceLocation(
        Integer pageNumber,
        String sheetName,
        Integer rowNumber,
        Integer columnNumber,
        String cellReference
) {
    public static SourceLocation forPdfPage(int pageNumber) {
        return new SourceLocation(pageNumber, null, null, null, null);
    }

    public static SourceLocation forExcelCell(
            String sheetName, int rowNumber, int columnNumber, String cellReference) {
        return new SourceLocation(null, sheetName, rowNumber, columnNumber, cellReference);
    }
}
