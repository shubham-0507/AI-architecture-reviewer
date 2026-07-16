package com.reviewer.service;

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
import com.reviewer.dto.AnalysisReport;
import com.reviewer.dto.Violation;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;

@Service
public class PdfReportService {

    private static final Font TITLE_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.DARK_GRAY);
    private static final Font HEADING_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.DARK_GRAY);
    private static final Font BODY_FONT = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);

    public byte[] generate(AnalysisReport report) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 42, 42);
            PdfWriter.getInstance(document, output);
            document.open();
            document.add(new Paragraph("AI Architecture Review", TITLE_FONT));
            document.add(new Paragraph("Report ID: " + report.reportId(), BODY_FONT));
            document.add(new Paragraph(" "));
            addMetadata(document, report);
            addSummary(document, report);
            addViolations(document, report);
            document.close();
            return output.toByteArray();
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to generate PDF architecture report.", exception);
        }
    }

    private void addMetadata(Document document, AnalysisReport report) throws Exception {
        document.add(new Paragraph("Project Metrics", HEADING_FONT));
        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        addHeader(table, "Classes"); addHeader(table, "Methods"); addHeader(table, "Source files"); addHeader(table, "Lines of code");
        addCell(table, String.valueOf(report.metadata().totalClasses()));
        addCell(table, String.valueOf(report.metadata().totalMethods()));
        addCell(table, String.valueOf(report.metadata().totalSourceFiles()));
        addCell(table, String.valueOf(report.metadata().totalLinesOfCode()));
        document.add(table);
        document.add(new Paragraph(" "));
    }

    private void addSummary(Document document, AnalysisReport report) throws Exception {
        document.add(new Paragraph("Executive Summary", HEADING_FONT));
        document.add(new Paragraph(report.aiExecutiveSummary(), BODY_FONT));
        document.add(new Paragraph(" "));
    }

    private void addViolations(Document document, AnalysisReport report) throws Exception {
        document.add(new Paragraph("Detected Violations (" + report.violations().size() + ")", HEADING_FONT));
        PdfPTable table = new PdfPTable(new float[]{1.3f, 2.4f, 0.5f, 4.2f});
        table.setWidthPercentage(100);
        addHeader(table, "Rule"); addHeader(table, "File"); addHeader(table, "Line"); addHeader(table, "Description");
        for (Violation violation : report.violations()) {
            addCell(table, violation.ruleName());
            addCell(table, violation.fileName());
            addCell(table, String.valueOf(violation.lineNumber()));
            addCell(table, violation.description());
        }
        document.add(table);
    }

    private void addHeader(PdfPTable table, String value) {
        PdfPCell cell = new PdfPCell(new Phrase(value, HEADING_FONT));
        cell.setBackgroundColor(new Color(230, 236, 245));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(5);
        table.addCell(cell);
    }

    private void addCell(PdfPTable table, String value) {
        PdfPCell cell = new PdfPCell(new Phrase(value == null ? "" : value, BODY_FONT));
        cell.setPadding(4);
        table.addCell(cell);
    }
}
