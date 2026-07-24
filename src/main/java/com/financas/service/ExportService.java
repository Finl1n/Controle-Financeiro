package com.financas.service;

import com.financas.dto.CategorySummaryResponse;
import com.financas.dto.MonthlyReportResponse;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.YearMonth;

@Service
public class ExportService {

    private final ReportService reportService;

    public ExportService(ReportService reportService) {
        this.reportService = reportService;
    }

    public byte[] exportMonthlyReportPdf(YearMonth month, Long categoryId) {
        var report = reportService.generateMonthlyReport(month, categoryId);
        try (var output = new ByteArrayOutputStream()) {
            var document = new Document(PageSize.A4.rotate());
            PdfWriter.getInstance(document, output);
            document.open();
            document.add(new Paragraph("Relatório mensal - " + report.month(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18)));
            document.add(new Paragraph("Receitas: " + format(report.totalRevenue()) + " | Despesas: " + format(report.totalExpense()) + " | Saldo: " + format(report.balance())));
            document.add(createTable("Receitas por categoria", report.revenueByCategory()));
            document.add(createTable("Despesas por categoria", report.expenseByCategory()));
            document.add(createGoalsTable(report));
            document.close();
            return output.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Falha ao gerar PDF", ex);
        }
    }

    public byte[] exportMonthlyReportXlsx(YearMonth month, Long categoryId) {
        MonthlyReportResponse report = reportService.generateMonthlyReport(month, categoryId);
        try (var workbook = new XSSFWorkbook(); var output = new ByteArrayOutputStream()) {
            var summarySheet = workbook.createSheet("Resumo");
            writeSummary(summarySheet, report);

            var revenueSheet = workbook.createSheet("Receitas");
            writeCategorySheet(revenueSheet, report.revenueByCategory());

            var expenseSheet = workbook.createSheet("Despesas");
            writeCategorySheet(expenseSheet, report.expenseByCategory());

            var goalSheet = workbook.createSheet("Metas");
            writeGoalsSheet(goalSheet, report);

            workbook.write(output);
            return output.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Falha ao gerar Excel", ex);
        }
    }

    private PdfPTable createTable(String title, java.util.List<CategorySummaryResponse> items) {
        var table = new PdfPTable(3);
        table.setWidthPercentage(100);
        addHeaderCell(table, title);
        addHeaderCell(table, "Valor");
        addHeaderCell(table, "Cor");
        if (items.isEmpty()) {
            addDataCell(table, "Sem dados");
            addDataCell(table, "-");
            addDataCell(table, "-");
            return table;
        }
        for (var item : items) {
            addDataCell(table, item.categoryName());
            addDataCell(table, format(item.amount()));
            addDataCell(table, item.color());
        }
        return table;
    }

    private PdfPTable createGoalsTable(MonthlyReportResponse report) {
        var table = new PdfPTable(4);
        table.setWidthPercentage(100);
        addHeaderCell(table, "Meta");
        addHeaderCell(table, "Atual");
        addHeaderCell(table, "Alvo");
        addHeaderCell(table, "Progresso");
        if (report.goals().isEmpty()) {
            addDataCell(table, "Sem metas");
            addDataCell(table, "-");
            addDataCell(table, "-");
            addDataCell(table, "-");
            return table;
        }
        report.goals().forEach(goal -> {
            addDataCell(table, goal.name());
            addDataCell(table, format(goal.currentAmount()));
            addDataCell(table, format(goal.targetAmount()));
            addDataCell(table, goal.progressPercent().toPlainString() + "%");
        });
        return table;
    }

    private void addHeaderCell(PdfPTable table, String text) {
        var cell = new PdfPCell(new Phrase(text, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11)));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(cell);
    }

    private void addDataCell(PdfPTable table, String text) {
        table.addCell(new PdfPCell(new Phrase(text)));
    }

    private void writeSummary(org.apache.poi.ss.usermodel.Sheet sheet, MonthlyReportResponse report) {
        var title = sheet.createRow(0);
        title.createCell(0).setCellValue("Relatório mensal");
        title.createCell(1).setCellValue(report.month());
        var row = sheet.createRow(2);
        row.createCell(0).setCellValue("Receitas");
        row.createCell(1).setCellValue(report.totalRevenue().doubleValue());
        row.createCell(2).setCellValue("Despesas");
        row.createCell(3).setCellValue(report.totalExpense().doubleValue());
        row.createCell(4).setCellValue("Saldo");
        row.createCell(5).setCellValue(report.balance().doubleValue());
    }

    private void writeCategorySheet(org.apache.poi.ss.usermodel.Sheet sheet, java.util.List<CategorySummaryResponse> items) {
        var header = sheet.createRow(0);
        header.createCell(0).setCellValue("Categoria");
        header.createCell(1).setCellValue("Valor");
        header.createCell(2).setCellValue("Cor");
        for (int i = 0; i < items.size(); i++) {
            var row = sheet.createRow(i + 1);
            row.createCell(0).setCellValue(items.get(i).categoryName());
            row.createCell(1).setCellValue(items.get(i).amount().doubleValue());
            row.createCell(2).setCellValue(items.get(i).color());
        }
    }

    private void writeGoalsSheet(org.apache.poi.ss.usermodel.Sheet sheet, MonthlyReportResponse report) {
        var header = sheet.createRow(0);
        header.createCell(0).setCellValue("Meta");
        header.createCell(1).setCellValue("Atual");
        header.createCell(2).setCellValue("Alvo");
        header.createCell(3).setCellValue("Progresso");
        for (int i = 0; i < report.goals().size(); i++) {
            var goal = report.goals().get(i);
            var row = sheet.createRow(i + 1);
            row.createCell(0).setCellValue(goal.name());
            row.createCell(1).setCellValue(goal.currentAmount().doubleValue());
            row.createCell(2).setCellValue(goal.targetAmount().doubleValue());
            row.createCell(3).setCellValue(goal.progressPercent().doubleValue());
        }
    }

    private String format(BigDecimal amount) {
        return amount == null ? "0,00" : amount.toPlainString();
    }
}
