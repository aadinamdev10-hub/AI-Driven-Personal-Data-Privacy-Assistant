package com.privacyassistant.audit;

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
import com.privacyassistant.user.User;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public AuditLog log(Long userId, String action, String queryType, String mechanism,
                        double epsilonConsumed, double deltaValue, double sensitivityScore,
                        Double riskScore, String details) {
        AuditLog entry = new AuditLog();
        entry.setUserId(userId);
        entry.setAction(action);
        entry.setQueryType(queryType);
        entry.setMechanism(mechanism);
        entry.setEpsilonConsumed(epsilonConsumed);
        entry.setDeltaValue(deltaValue);
        entry.setSensitivityScore(sensitivityScore);
        entry.setRiskScore(riskScore);
        entry.setDetails(details);
        return auditLogRepository.save(entry);
    }

    public List<AuditLog> getLogsForUser(User user) {
        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            return auditLogRepository.findAllByOrderByCreatedAtDesc();
        }
        return auditLogRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
    }

    public byte[] generatePdfReport(User user) {
        List<AuditLog> logs = getLogsForUser(user);
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 42, 42);
            PdfWriter.getInstance(document, baos);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(31, 56, 100));
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new Color(31, 56, 100));
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.BLACK);

            Paragraph title = new Paragraph("AI-Driven Personal Data Privacy Assistant — Audit Report", titleFont);
            title.setAlignment(Element.ALIGN_LEFT);
            document.add(title);

            document.add(new Paragraph(
                    String.format("Subject: %s (%s) | Code: %s | Remaining Budget: %.2f / %.2f (Queries: %d/%d)",
                            user.getName(), user.getEmail(), user.getUserCode(),
                            user.getRemainingEpsilon(), user.getMaxEpsilonBudget(),
                            user.getQueryCount(), user.getMaxQueries()),
                    subtitleFont));
            document.add(new Paragraph("GDPR Compliance Evidence & Differential Privacy Ledger", subtitleFont));
            document.add(new Paragraph(" "));

            Paragraph section = new Paragraph("Immutable Audit Events (" + logs.size() + " records)", sectionFont);
            document.add(section);
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(new float[]{2.2f, 2.0f, 1.4f, 1.1f, 3.3f});
            table.setWidthPercentage(100);

            String[] headers = {"Timestamp", "Action", "Mechanism", "Epsilon", "Details"};
            for (String h : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
                cell.setBackgroundColor(new Color(31, 56, 100));
                cell.setPadding(6);
                table.addCell(cell);
            }

            for (AuditLog log : logs) {
                table.addCell(new Phrase(TS_FMT.format(log.getCreatedAt()), cellFont));
                table.addCell(new Phrase(safe(log.getAction()), cellFont));
                table.addCell(new Phrase(safe(log.getMechanism()), cellFont));
                table.addCell(new Phrase(String.format("%.2f", log.getEpsilonConsumed()), cellFont));
                table.addCell(new Phrase(safe(log.getDetails()), cellFont));
            }

            document.add(table);
            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate PDF audit report", e);
        }
    }

    private static String safe(String v) {
        return v == null ? "-" : v;
    }
}
