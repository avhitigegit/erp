package com.erp.platform.api;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class ExcelExportServiceTest {

    private final ExcelExportService service = new ExcelExportService();

    @Test
    void export_producesValidXlsx() throws IOException {
        List<String> headers = List.of("Name", "Amount", "Status");
        List<List<Object>> rows = List.of(
                List.of("Invoice A", new BigDecimal("1500.00"), "open"),
                List.of("Invoice B", new BigDecimal("2000.50"), "paid")
        );

        byte[] data = service.export("Test Sheet", headers, rows);

        assertThat(data).isNotEmpty();
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(data))) {
            Sheet sheet = wb.getSheet("Test Sheet");
            assertThat(sheet).isNotNull();
            assertThat(sheet.getLastRowNum()).isEqualTo(2);

            Row headerRow = sheet.getRow(0);
            assertThat(headerRow.getCell(0).getStringCellValue()).isEqualTo("Name");
            assertThat(headerRow.getCell(1).getStringCellValue()).isEqualTo("Amount");
            assertThat(headerRow.getCell(2).getStringCellValue()).isEqualTo("Status");

            Row dataRow1 = sheet.getRow(1);
            assertThat(dataRow1.getCell(0).getStringCellValue()).isEqualTo("Invoice A");
            assertThat(dataRow1.getCell(1).getNumericCellValue()).isEqualTo(1500.00);
            assertThat(dataRow1.getCell(2).getStringCellValue()).isEqualTo("open");
        }
    }

    @Test
    void export_headerRowIsBold() throws IOException {
        byte[] data = service.export("Sheet", List.of("Col"), List.of());

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(data))) {
            Row headerRow = wb.getSheetAt(0).getRow(0);
            Font font = wb.getFontAt(headerRow.getCell(0).getCellStyle().getFontIndex());
            assertThat(font.getBold()).isTrue();
        }
    }

    @Test
    void export_emptyRowsProducesHeaderOnly() throws IOException {
        byte[] data = service.export("Empty", List.of("A", "B"), List.of());

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(data))) {
            Sheet sheet = wb.getSheetAt(0);
            assertThat(sheet.getLastRowNum()).isEqualTo(0);
            assertThat(sheet.getRow(0).getLastCellNum()).isEqualTo((short) 2);
        }
    }

    @Test
    void export_nullValueBecomesBlankCell() throws IOException {
        List<List<Object>> rows = List.of(Arrays.asList("Name", null, "x"));

        byte[] data = service.export("S", List.of("A", "B", "C"), rows);

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(data))) {
            Row row = wb.getSheetAt(0).getRow(1);
            assertThat(row.getCell(1).getCellType()).isEqualTo(CellType.BLANK);
        }
    }

    @Test
    void export_sheetNameTruncatedAt31Chars() throws IOException {
        String longName = "A".repeat(40);
        byte[] data = service.export(longName, List.of("X"), List.of());

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(data))) {
            assertThat(wb.getSheetName(0)).hasSize(31);
        }
    }
}
