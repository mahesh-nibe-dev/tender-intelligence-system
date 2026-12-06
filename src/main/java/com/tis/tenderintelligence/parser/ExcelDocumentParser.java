package com.tis.tenderintelligence.parser;

import com.tis.tenderintelligence.exception.CorruptedDocumentException;
import com.tis.tenderintelligence.exception.EncryptedDocumentException;
import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.model.ParsedDocument;
import com.tis.tenderintelligence.model.ParsedSheet;
import com.tis.tenderintelligence.model.ParsedTextBlock;
import com.tis.tenderintelligence.model.ParsingStatus;
import com.tis.tenderintelligence.model.SourceLocation;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.ooxml.POIXMLException;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.util.RecordFormatException;
import org.springframework.stereotype.Component;

@Component
public class ExcelDocumentParser implements DocumentParser {

    @Override
    public boolean supports(DocumentFormat format) {
        return format == DocumentFormat.XLSX || format == DocumentFormat.XLS;
    }

    @Override
    public ParsedDocument parse(Path documentPath, String originalFilename) {
        DocumentFormat detectedFormat = inferExcelFormat(originalFilename);

        try (Workbook workbook = WorkbookFactory.create(documentPath.toFile(), null, true)) {
            DataFormatter formatter = new DataFormatter();
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();

            List<ParsedSheet> parsedSheets = new ArrayList<>();
            List<ParsedTextBlock> allBlocks = new ArrayList<>();
            List<String> warnings = new ArrayList<>();

            for (int sheetIndex = 0; sheetIndex < workbook.getNumberOfSheets(); sheetIndex++) {
                Sheet sheet = workbook.getSheetAt(sheetIndex);
                String sheetName = sheet.getSheetName();
                List<ParsedTextBlock> sheetBlocks = extractSheetBlocks(sheet, sheetName, formatter, evaluator, warnings);
                parsedSheets.add(new ParsedSheet(sheetName, sheetBlocks));
                allBlocks.addAll(sheetBlocks);
            }

            ParsingStatus status = warnings.isEmpty() ? ParsingStatus.SUCCESS : ParsingStatus.PARTIAL_SUCCESS;
            return new ParsedDocument(
                    originalFilename,
                    detectedFormat,
                    status,
                    List.of(),
                    List.copyOf(parsedSheets),
                    List.copyOf(allBlocks),
                    List.copyOf(warnings)
            );
        } catch (org.apache.poi.EncryptedDocumentException ex) {
            throw new EncryptedDocumentException("Encrypted Excel workbooks are not supported", ex);
        } catch (IOException | POIXMLException | RecordFormatException
                 | IllegalArgumentException | IllegalStateException ex) {
            throw new CorruptedDocumentException("Failed to read Excel workbook; file may be corrupted or invalid", ex);
        }
    }

    private List<ParsedTextBlock> extractSheetBlocks(
            Sheet sheet,
            String sheetName,
            DataFormatter formatter,
            FormulaEvaluator evaluator,
            List<String> warnings) {
        List<ParsedTextBlock> blocks = new ArrayList<>();
        for (Row row : sheet) {
            for (Cell cell : row) {
                if (cell.getCellType() == CellType.BLANK) {
                    continue;
                }
                String formattedValue = formatCellSafely(cell, sheetName, formatter, evaluator, warnings);
                if (formattedValue == null || formattedValue.isBlank()) {
                    continue;
                }
                int rowNumber = row.getRowNum() + 1;
                int columnNumber = cell.getColumnIndex() + 1;
                String cellRef = new CellReference(row.getRowNum(), cell.getColumnIndex()).formatAsString();
                SourceLocation source = SourceLocation.forExcelCell(sheetName, rowNumber, columnNumber, cellRef);
                blocks.add(new ParsedTextBlock(formattedValue.trim(), source));
            }
        }
        return List.copyOf(blocks);
    }

    private String formatCellSafely(
            Cell cell,
            String sheetName,
            DataFormatter formatter,
            FormulaEvaluator evaluator,
            List<String> warnings) {
        if (cell.getCellType() != CellType.FORMULA) {
            return formatter.formatCellValue(cell);
        }
        try {
            return formatter.formatCellValue(cell, evaluator);
        } catch (RuntimeException ex) {
            String cellRef = new CellReference(cell).formatAsString();
            warnings.add("Formula evaluation failed at " + sheetName + "!" + cellRef + "; used cached/raw fallback");
            return formatFormulaFallback(cell, formatter);
        }
    }

    private String formatFormulaFallback(Cell cell, DataFormatter formatter) {
        return switch (cell.getCachedFormulaResultType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> formatter.formatCellValue(cell);
            case BOOLEAN -> Boolean.toString(cell.getBooleanCellValue());
            case ERROR -> "";
            default -> cell.getCellFormula();
        };
    }

    private DocumentFormat inferExcelFormat(String filename) {
        if (filename != null && filename.toLowerCase().endsWith(".xls")) {
            return DocumentFormat.XLS;
        }
        return DocumentFormat.XLSX;
    }
}
