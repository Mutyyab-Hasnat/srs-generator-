package com.srsgen.export;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import com.srsgen.model.Srs;
import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Writes the finished SRS as a formatted A4 PDF (OpenPDF). */
public final class PdfExporter {
    private static final Color BRAND = new Color(0x4B, 0x3F, 0xD1);
    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 28, BRAND);
    private static final Font H1 = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, BRAND);
    private static final Font H2 = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.DARK_GRAY);
    private static final Font BODY = FontFactory.getFont(FontFactory.HELVETICA, 10.5f, Color.BLACK);
    private static final Font BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
    private static final Font SMALL = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY);
    private static final Font HEAD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);

    private PdfExporter() { }

    public static void export(Srs s, File out) throws IOException {
        Document d = new Document(PageSize.A4, 56, 56, 64, 64);
        try (FileOutputStream fos = new FileOutputStream(out)) {
            PdfWriter w = PdfWriter.getInstance(d, fos);
            final String name = clean(s.title);
            w.setPageEvent(new PdfPageEventHelper() {
                @Override
                public void onEndPage(PdfWriter wr, Document doc) {
                    ColumnText.showTextAligned(wr.getDirectContent(), Element.ALIGN_CENTER,
                            new Phrase("SRS - " + name + "   |   Page " + wr.getPageNumber(), SMALL),
                            (doc.right() + doc.left()) / 2, doc.bottom() - 22, 0);
                }
            });
            d.open();
            try {
                build(d, s);
            } finally {
                d.close();
            }
        } catch (DocumentException e) {
            throw new IOException("PDF error: " + e.getMessage(), e);
        }
    }

    private static void build(Document d, Srs s) throws DocumentException, IOException {
        Paragraph t = new Paragraph(clean(s.title), TITLE);
        t.setSpacingBefore(170);
        t.setAlignment(Element.ALIGN_CENTER);
        d.add(t);
        Paragraph st = new Paragraph("Software Requirements Specification", H1);
        st.setAlignment(Element.ALIGN_CENTER);
        st.setSpacingBefore(10);
        d.add(st);
        Paragraph meta = new Paragraph("Generated on " + LocalDate.now() + " by the AI-Based SRS Generator", SMALL);
        meta.setAlignment(Element.ALIGN_CENTER);
        meta.setSpacingBefore(24);
        d.add(meta);
        d.newPage();

        h1(d, "1. Introduction");
        h2(d, "1.1 Purpose");
        body(d, s.purpose);
        h2(d, "1.2 Scope");
        label(d, "In scope");
        bullets(d, s.inScope);
        label(d, "Out of scope");
        bullets(d, s.outOfScope);
        h2(d, "1.3 Product Vision");
        body(d, s.vision);
        h2(d, "1.4 Definitions");
        List<String[]> rows = new ArrayList<>();
        for (Srs.Term x : s.definitions) rows.add(new String[] {x.term, x.meaning});
        table(d, new float[] {1, 3}, new String[] {"Term", "Meaning"}, rows);

        h1(d, "2. Overall Description");
        h2(d, "2.1 Actors and Stakeholders");
        rows = new ArrayList<>();
        for (Srs.Actor a : s.actors) rows.add(new String[] {a.name, a.role});
        table(d, new float[] {1, 3}, new String[] {"Actor", "Role"}, rows);
        h2(d, "2.2 Assumptions");
        bullets(d, s.assumptions);
        h2(d, "2.3 Constraints");
        bullets(d, s.constraints);

        h1(d, "3. Functional Requirements");
        rows = new ArrayList<>();
        for (Srs.Requirement r : s.functional) rows.add(new String[] {r.id, r.title + "\n" + r.description, r.priority});
        table(d, new float[] {1, 6, 1.3f}, new String[] {"ID", "Requirement", "Priority"}, rows);

        h1(d, "4. Non-Functional Requirements");
        rows = new ArrayList<>();
        for (Srs.Requirement r : s.nonFunctional) rows.add(new String[] {r.id, r.category, r.title + "\n" + r.description});
        table(d, new float[] {1, 2, 6}, new String[] {"ID", "Category", "Requirement"}, rows);

        h1(d, "5. Use Cases");
        image(d, s.useCaseDiagram);
        rows = new ArrayList<>();
        for (Srs.UseCase u : s.useCases) rows.add(new String[] {u.id, u.name, u.actor, u.description});
        table(d, new float[] {1, 2.5f, 2, 5}, new String[] {"ID", "Use case", "Actor", "Description"}, rows);

        h1(d, "6. Domain Model (Class Diagram)");
        image(d, s.classDiagram);
    }

    private static void h1(Document d, String text) throws DocumentException {
        Paragraph p = new Paragraph(clean(text), H1);
        p.setSpacingBefore(16);
        p.setSpacingAfter(6);
        d.add(p);
    }

    private static void h2(Document d, String text) throws DocumentException {
        Paragraph p = new Paragraph(clean(text), H2);
        p.setSpacingBefore(8);
        p.setSpacingAfter(4);
        d.add(p);
    }

    private static void label(Document d, String text) throws DocumentException {
        d.add(new Paragraph(clean(text) + ":", BOLD));
    }

    private static void body(Document d, String text) throws DocumentException {
        Paragraph p = new Paragraph(clean(text), BODY);
        p.setSpacingAfter(4);
        d.add(p);
    }

    private static void bullets(Document d, List<String> items) throws DocumentException {
        for (String item : items) {
            Paragraph p = new Paragraph(new Chunk("-  " + clean(item), BODY));
            p.setIndentationLeft(14);
            d.add(p);
        }
    }

    private static void table(Document d, float[] widths, String[] head, List<String[]> rows) throws DocumentException {
        if (rows.isEmpty()) return;
        PdfPTable t = new PdfPTable(widths.length);
        t.setWidthPercentage(100);
        t.setWidths(widths);
        t.setSpacingBefore(4);
        t.setSpacingAfter(8);
        for (String h : head) {
            PdfPCell c = new PdfPCell(new Phrase(h, HEAD));
            c.setBackgroundColor(BRAND);
            c.setPadding(5);
            t.addCell(c);
        }
        t.setHeaderRows(1);
        for (String[] r : rows) {
            for (String v : r) {
                PdfPCell c = new PdfPCell(new Phrase(clean(v), BODY));
                c.setPadding(5);
                c.setBorderColor(new Color(0xCC, 0xCC, 0xCC));
                t.addCell(c);
            }
        }
        d.add(t);
    }

    private static void image(Document d, byte[] png) throws DocumentException, IOException {
        if (png == null) {
            body(d, "(The diagram could not be generated.)");
            return;
        }
        Image img = Image.getInstance(png);
        img.scaleToFit(d.right() - d.left(), 600);
        img.setAlignment(Element.ALIGN_CENTER);
        d.add(img);
    }

    /** Keeps only characters the built-in PDF fonts can draw. */
    private static String clean(String s) {
        if (s == null) return "";
        return s.replaceAll("[^\\x20-\\x7E\\u00A0-\\u00FF\\u2013\\u2014\\u2018\\u2019\\u201C\\u201D\\u2022\\u2026\\n]", "").trim();
    }
}
