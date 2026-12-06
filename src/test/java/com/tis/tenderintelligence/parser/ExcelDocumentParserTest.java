package com.tis.tenderintelligence.parser;

import com.tis.tenderintelligence.exception.CorruptedDocumentException;
import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.model.ParsedDocument;
import com.tis.tenderintelligence.model.ParsedTextBlock;
import com.tis.tenderintelligence.model.ParsingStatus;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExcelDocumentParserTest {

    @TempDir
    Path tempDir;

    private final ExcelDocumentParser parser = new ExcelDocumentParser();

    @Test
    void parsesMultiSheetXlsxWithAllCellTypesFormulasAndReferences() throws IOException {
        Path xlsx = tempDir.resolve("tender.xlsx");
        try (Workbook workbook = new XSSFWorkbook()) {
            populateSampleWorkbook(workbook);
            try (var out = Files.newOutputStream(xlsx)) {
                workbook.write(out);
            }
        }

        ParsedDocument result = parser.parse(xlsx, "tender.xlsx");

        assertThat(result.documentFormat()).isEqualTo(DocumentFormat.XLSX);
        assertThat(result.parsingStatus()).isEqualTo(ParsingStatus.SUCCESS);
        assertThat(result.sheets()).hasSize(2);
        assertThat(result.sheets().get(0).sheetName()).isEqualTo("PumpSpecs");
        assertThat(result.sheets().get(1).sheetName()).isEqualTo("Commercial");

        assertThat(result.content())
                .extracting(ParsedTextBlock::text)
                .contains("Flow Rate", "150", "TRUE", "2026-12-20", "300", "ISO 9001 Required");

        ParsedTextBlock formulaBlock = result.content().stream()
                .filter(b -> "300".equals(b.text()))
                .findFirst()
                .orElseThrow();
        assertThat(formulaBlock.source().sheetName()).isEqualTo("PumpSpecs");
        assertThat(formulaBlock.source().rowNumber()).isEqualTo(5);
        assertThat(formulaBlock.source().columnNumber()).isEqualTo(2);
        assertThat(formulaBlock.source().cellReference()).isEqualTo("B5");
    }

    @Test
    void parsesLegacyXlsWorkbookPreservingSheetAndCellReferences() throws IOException {
        Path xls = tempDir.resolve("legacy.xls");
        try (Workbook workbook = new HSSFWorkbook()) {
            populateSampleWorkbook(workbook);
            try (var out = Files.newOutputStream(xls)) {
                workbook.write(out);
            }
        }

        ParsedDocument result = parser.parse(xls, "legacy.xls");

        assertThat(result.documentFormat()).isEqualTo(DocumentFormat.XLS);
        assertThat(result.parsingStatus()).isEqualTo(ParsingStatus.SUCCESS);
        assertThat(result.sheets()).hasSize(2);
        assertThat(result.content())
                .extracting(ParsedTextBlock::text)
                .contains("Flow Rate", "150", "300", "ISO 9001 Required");
    }

    @Test
    void rejectsCorruptedWorkbookAndArbitraryZipArchive() throws IOException {
        Path corruptXlsx = tempDir.resolve("corrupt.xlsx");
        Files.writeString(corruptXlsx, "not-an-excel-file", StandardCharsets.UTF_8);

        Path plainZip = tempDir.resolve("plain.xlsx");
        ByteArrayOutputStream zipBytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(zipBytes)) {
            zip.putNextEntry(new ZipEntry("random.txt"));
            zip.write("hello".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        Files.write(plainZip, zipBytes.toByteArray());

        assertThatThrownBy(() -> parser.parse(corruptXlsx, "corrupt.xlsx"))
                .isInstanceOf(CorruptedDocumentException.class);

        assertThatThrownBy(() -> parser.parse(plainZip, "plain.xlsx"))
                .isInstanceOf(CorruptedDocumentException.class);
    }

    private void populateSampleWorkbook(Workbook workbook) {
        Sheet specs = workbook.createSheet("PumpSpecs");
        Row row1 = specs.createRow(0);
        row1.createCell(0).setCellValue("Flow Rate");
        row1.createCell(1).setCellValue(150);

        Row row2 = specs.createRow(1);
        row2.createCell(0).setCellValue("Witness Test");
        row2.createCell(1).setCellValue(true);

        Row row3 = specs.createRow(2);
        row3.createCell(0).setCellValue("Due Date");
        Cell dateCell = row3.createCell(1);
        CellStyle dateStyle = workbook.createCellStyle();
        CreationHelper helper = workbook.getCreationHelper();
        dateStyle.setDataFormat(helper.createDataFormat().getFormat("yyyy-mm-dd"));
        dateCell.setCellStyle(dateStyle);
        dateCell.setCellValue(LocalDate.of(2026, 12, 20));

        // Blank cell row4 col 0 intentionally skipped
        Row row4 = specs.createRow(3);
        row4.createCell(0);
        row4.createCell(1).setCellValue(150);

        Row row5 = specs.createRow(4);
        row5.createCell(0).setCellValue("Total Flow");
        row5.createCell(1).setCellFormula("B1+B4");

        Sheet commercial = workbook.createSheet("Commercial");
        commercial.createRow(0).createCell(0).setCellValue("ISO 9001 Required");
    }
}
