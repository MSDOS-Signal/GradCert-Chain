package com.gradcert.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.gradcert.model.CertRecord;
import com.gradcert.model.ChainBlock;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.Map;

@Service
public class PdfQrService {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static BaseFont CJK;

    private synchronized BaseFont cjk() {
        if (CJK != null) return CJK;
        String[] candidates = {
                "C:/Windows/Fonts/simhei.ttf",
                "C:/Windows/Fonts/Deng.ttf",
                "C:/Windows/Fonts/msyh.ttc,0",
                "C:/Windows/Fonts/simsun.ttc,0"
        };
        for (String c : candidates) {
            try {
                String path = c;
                if (path.endsWith(",0")) {
                    path = path.substring(0, path.length() - 2);
                }
                if (!Files.exists(Path.of(path))) continue;
                CJK = BaseFont.createFont(c, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                return CJK;
            } catch (Exception ignored) {
            }
        }
        try {
            CJK = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
        } catch (Exception e) {
            throw new IllegalStateException("无法加载字体", e);
        }
        return CJK;
    }

    public byte[] qrPng(String content, int size) {
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            hints.put(EncodeHintType.MARGIN, 1);
            BitMatrix matrix = new MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("二维码生成失败", e);
        }
    }

    public byte[] certPdf(CertRecord cert, ChainBlock block, String verifyUrl) {
        Document doc = new Document(PageSize.A4, 52, 52, 58, 46);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();
            BaseFont bf = cjk();
            Font title = new Font(bf, 24, Font.BOLD, new Color(20, 32, 50));
            Font sub = new Font(bf, 11, Font.NORMAL, new Color(120, 128, 140));
            Font label = new Font(bf, 11, Font.BOLD, new Color(90, 100, 115));
            Font value = new Font(bf, 12, Font.NORMAL, new Color(24, 32, 45));
            Font small = new Font(bf, 9, Font.NORMAL, new Color(120, 128, 140));
            Font mono = new Font(BaseFont.createFont(BaseFont.COURIER, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED), 8.5f,
                    Font.NORMAL, new Color(60, 70, 85));

            Paragraph t = new Paragraph("毕业证书区块链存证凭证", title);
            t.setAlignment(Element.ALIGN_CENTER);
            t.setSpacingAfter(6);
            doc.add(t);

            Paragraph s = new Paragraph("石家庄信息工程职业学院 · 区块链存证中心 · SHA-256 单链存证", sub);
            s.setAlignment(Element.ALIGN_CENTER);
            s.setSpacingAfter(22);
            doc.add(s);

            PdfPTable table = new PdfPTable(new float[]{1.1f, 2.2f, 1.1f, 2.2f});
            table.setWidthPercentage(100);
            table.setSpacingAfter(16);
            addRow(table, "证书编号", cert.getCertNo(), "版本", "V" + cert.getVersion(), label, value);
            addRow(table, "姓名", cert.getStudentName(), "学号", cert.getStudentNo(), label, value);
            addRow(table, "专业", cert.getMajor(), "学位", cert.getDegree(), label, value);
            addRow(table, "毕业时间", cert.getGraduateDate(), "状态", statusText(cert.getStatus()), label, value);
            addRow(table, "有效期至", cert.getValidUntil() == null ? "长期有效" : cert.getValidUntil().toString(),
                    "存证时间", cert.getCreatedAt() == null ? "-" : cert.getCreatedAt().format(TS), label, value);
            doc.add(table);

            Paragraph h2 = new Paragraph("链上存证信息", new Font(bf, 13, Font.BOLD, new Color(20, 32, 50)));
            h2.setSpacingBefore(6);
            h2.setSpacingAfter(8);
            doc.add(h2);

            PdfPTable chain = new PdfPTable(new float[]{1f, 3f});
            chain.setWidthPercentage(100);
            chain.setSpacingAfter(12);
            String tsText = block == null ? "-" : Instant.ofEpochMilli(block.getTimestamp())
                    .atZone(ZoneId.systemDefault()).format(TS);
            addChainRow(chain, "区块高度", block == null ? "-" : String.valueOf(block.getBlockIndex()), label, mono);
            addChainRow(chain, "时间戳", tsText, label, value);
            addChainRow(chain, "前序哈希", block == null ? "-" : block.getPrevHash(), label, mono);
            addChainRow(chain, "当前哈希", block == null ? "-" : block.getHash(), label, mono);
            addChainRow(chain, "文件哈希", cert.getFileHash(), label, mono);
            addChainRow(chain, "哈希算法", "SHA-256(index + prevHash + timestamp + data)", label, value);
            doc.add(chain);

            byte[] qr = qrPng(verifyUrl, 320);
            Image img = Image.getInstance(qr);
            img.scaleAbsolute(92, 92);
            img.setAlignment(Element.ALIGN_RIGHT);

            PdfPTable footer = new PdfPTable(new float[]{3f, 1f});
            footer.setWidthPercentage(100);
            PdfPCell c1 = new PdfPCell();
            c1.setBorder(Rectangle.NO_BORDER);
            Paragraph p1 = new Paragraph("校验方式：扫描右侧二维码，或访问在线校验页输入证书编号 / 文件哈希。", small);
            p1.setSpacingAfter(6);
            c1.addElement(p1);
            c1.addElement(new Paragraph(verifyUrl, small));
            PdfPCell c2 = new PdfPCell(img, false);
            c2.setBorder(Rectangle.NO_BORDER);
            c2.setHorizontalAlignment(Element.ALIGN_RIGHT);
            footer.addCell(c1);
            footer.addCell(c2);
            doc.add(footer);

            Paragraph note = new Paragraph(
                    "本凭证由区块链存证系统自动生成，任何对证书内容的修改都会导致链上哈希校验失败。", small);
            note.setSpacingBefore(10);
            doc.add(note);
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            if (doc.isOpen()) doc.close();
            throw new IllegalStateException("PDF 生成失败：" + e.getMessage(), e);
        }
    }

    private void addRow(PdfPTable table, String l1, String v1, String l2, String v2, Font label, Font value) {
        table.addCell(cell(l1, label, new Color(246, 248, 252)));
        table.addCell(cell(v1 == null ? "-" : v1, value, Color.WHITE));
        table.addCell(cell(l2, label, new Color(246, 248, 252)));
        table.addCell(cell(v2 == null ? "-" : v2, value, Color.WHITE));
    }

    private void addChainRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        table.addCell(cell(label, labelFont, new Color(246, 248, 252)));
        table.addCell(cell(value == null ? "-" : value, valueFont, Color.WHITE));
    }

    private PdfPCell cell(String text, Font font, Color bg) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setBackgroundColor(bg);
        c.setPadding(7);
        c.setBorderColor(new Color(226, 232, 240));
        c.setVerticalAlignment(Element.ALIGN_MIDDLE);
        return c;
    }

    public static String statusText(String s) {
        return switch (s == null ? "" : s) {
            case "pending" -> "待审核";
            case "approved" -> "已生效";
            case "rejected" -> "已驳回";
            case "revoked" -> "已撤销";
            default -> s;
        };
    }
}
