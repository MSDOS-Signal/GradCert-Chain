package com.gradcert.service;

import com.gradcert.common.ApiException;
import com.gradcert.model.CertRecord;
import com.gradcert.model.ChainBlock;
import com.gradcert.model.User;
import com.gradcert.repo.CertRecordRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ImportService {

    private final CertRecordRepository certRepo;
    private final ChainService chainService;
    private final CertService certService;
    private final AuditService audit;

    @Transactional
    public Map<String, Object> importExcel(MultipartFile file, User operator) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("请上传 Excel 文件（.xlsx）");
        }
        List<Map<String, Object>> success = new ArrayList<>();
        List<Map<String, Object>> failed = new ArrayList<>();
        DataFormatter fmt = new DataFormatter();
        try (Workbook wb = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = wb.getSheetAt(0);
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                String certNo = fmt.formatCellValue(cell(row, 0)).trim();
                String name = fmt.formatCellValue(cell(row, 1)).trim();
                String studentNo = fmt.formatCellValue(cell(row, 2)).trim();
                String major = fmt.formatCellValue(cell(row, 3)).trim();
                String degree = fmt.formatCellValue(cell(row, 4)).trim();
                String graduateDate = fmt.formatCellValue(cell(row, 5)).trim();
                String validUntil = fmt.formatCellValue(cell(row, 6)).trim();
                if (certNo.isEmpty() && name.isEmpty() && studentNo.isEmpty()) {
                    continue;
                }
                int rowNo = i + 1;
                String reason = null;
                if (certNo.isEmpty()) reason = "证书编号为空";
                else if (name.isEmpty()) reason = "姓名为空";
                else if (studentNo.isEmpty()) reason = "学号为空";
                else if (certRepo.findByCertNo(certNo).isPresent()) reason = "证书编号已存在";
                if (reason != null) {
                    failed.add(failRow(rowNo, certNo, name, reason));
                    continue;
                }
                try {
                    CertRecord r = new CertRecord();
                    r.setCertNo(certNo);
                    r.setStudentName(name);
                    r.setStudentNo(studentNo);
                    r.setMajor(major);
                    r.setDegree(degree);
                    r.setGraduateDate(graduateDate);
                    r.setFileName("批量导入（无附件）");
                    r.setFileHash(com.gradcert.service.CryptoUtil.sha256Hex(certNo + "|" + studentNo + "|excel"));
                    r.setStatus("approved");
                    r.setVersion(1);
                    r.setOwnerId(null);
                    r.setOwnerName(name);
                    if (!validUntil.isEmpty()) {
                        try {
                            r.setValidUntil(LocalDate.parse(validUntil));
                        } catch (Exception ignored) {
                        }
                    }
                    r.setCreatedAt(LocalDateTime.now());
                    r.setUpdatedAt(LocalDateTime.now());
                    r = certRepo.save(r);
                    ChainBlock b = chainService.append(certService.buildData(r), r.getId(), r.getCertNo(),
                            operator.getUsername());
                    r.setBlockIndex(b.getBlockIndex());
                    r.setChainHash(b.getHash());
                    certRepo.save(r);

                    Map<String, Object> ok = new LinkedHashMap<>();
                    ok.put("row", rowNo);
                    ok.put("certNo", certNo);
                    ok.put("studentName", name);
                    ok.put("blockIndex", b.getBlockIndex());
                    ok.put("hash", b.getHash());
                    success.add(ok);
                } catch (Exception e) {
                    failed.add(failRow(rowNo, certNo, name, "写入失败：" + e.getMessage()));
                }
            }
            audit.log("批量导入", file.getOriginalFilename(),
                    "成功 " + success.size() + " 条，失败 " + failed.size() + " 条");
        } catch (Exception e) {
            throw ApiException.badRequest("Excel 解析失败：" + e.getMessage());
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("successCount", success.size());
        res.put("failedCount", failed.size());
        res.put("success", success);
        res.put("failed", failed);
        res.put("message", "批量导入完成：成功 " + success.size() + " 条，失败 " + failed.size() + " 条");
        return res;
    }

    public byte[] template() {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("毕业证批量导入");
            String[] headers = {"证书编号", "姓名", "学号", "专业", "学位", "毕业时间", "有效期至(可选 yyyy-MM-dd)"};
            Row head = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                head.createCell(i).setCellValue(headers[i]);
                sheet.setColumnWidth(i, 22 * 256);
            }
            String[][] demo = {
                    {"XHXX-2024-0001", "张明", "2024010101", "区块链技术应用", "专科", "2024-06-30", "2029-06-30"},
                    {"XHXX-2024-0002", "李思", "2024010102", "区块链技术应用", "专科", "2024-06-30", ""}
            };
            for (int r = 0; r < demo.length; r++) {
                Row row = sheet.createRow(r + 1);
                for (int c = 0; c < demo[r].length; c++) {
                    row.createCell(c).setCellValue(demo[r][c]);
                }
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("模板生成失败", e);
        }
    }

    private Cell cell(Row row, int idx) {
        Cell c = row.getCell(idx);
        return c;
    }

    private Map<String, Object> failRow(int rowNo, String certNo, String name, String reason) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("row", rowNo);
        m.put("certNo", certNo);
        m.put("studentName", name);
        m.put("reason", reason);
        return m;
    }
}
