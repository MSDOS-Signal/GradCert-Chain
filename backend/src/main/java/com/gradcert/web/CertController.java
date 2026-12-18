package com.gradcert.web;

import com.gradcert.common.ApiException;
import com.gradcert.model.CertRecord;
import com.gradcert.model.ChainBlock;
import com.gradcert.model.User;
import com.gradcert.model.VerifyLog;
import com.gradcert.repo.CertRecordRepository;
import com.gradcert.repo.ChainBlockRepository;
import com.gradcert.repo.UserRepository;
import com.gradcert.repo.VerifyLogRepository;
import com.gradcert.security.Ctx;
import com.gradcert.security.RequireRole;
import com.gradcert.service.CertService;
import com.gradcert.service.ImportService;
import com.gradcert.service.PdfQrService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/certs")
@RequiredArgsConstructor
public class CertController {

    private final CertService certService;
    private final CertRecordRepository certRepo;
    private final ChainBlockRepository blockRepo;
    private final VerifyLogRepository verifyLogRepo;
    private final UserRepository userRepo;
    private final PdfQrService pdfQrService;
    private final ImportService importService;

    /** 毕业生提交存证 */
    @RequireRole("GRADUATE")
    @PostMapping("/submit")
    public Map<String, Object> submit(@RequestParam String studentName,
                                      @RequestParam String studentNo,
                                      @RequestParam String major,
                                      @RequestParam String degree,
                                      @RequestParam String graduateDate,
                                      @RequestParam String certNo,
                                      @RequestParam(required = false) String validUntil,
                                      @RequestParam("file") MultipartFile file) {
        Ctx.Principal p = Ctx.get();
        User owner = userRepo.findById(p.getId()).orElseThrow(() -> ApiException.unauthorized("账号不存在"));
        CertRecord form = new CertRecord();
        form.setStudentName(studentName);
        form.setStudentNo(studentNo);
        form.setMajor(major);
        form.setDegree(degree);
        form.setGraduateDate(graduateDate);
        form.setCertNo(certNo);
        if (validUntil != null && !validUntil.isBlank()) {
            try {
                form.setValidUntil(java.time.LocalDate.parse(validUntil));
            } catch (Exception e) {
                throw ApiException.badRequest("有效期格式应为 yyyy-MM-dd");
            }
        }
        return certService.submit(form, file, owner);
    }

    /** 我的存证 */
    @RequireRole({"GRADUATE", "ACADEMIC", "SUPER_ADMIN"})
    @GetMapping("/mine")
    public List<Map<String, Object>> mine() {
        Ctx.Principal p = Ctx.get();
        return certService.filter(null, null, p.getId()).stream().map(certService::toCertMap).toList();
    }

    /** 存证管理列表（教务处 / 超管） */
    @RequireRole({"ACADEMIC", "SUPER_ADMIN"})
    @GetMapping
    public List<Map<String, Object>> list(@RequestParam(required = false) String status,
                                          @RequestParam(required = false) String keyword) {
        return certService.filter(status, keyword, null).stream().map(certService::toCertMap).toList();
    }

    @RequireRole({"ACADEMIC", "SUPER_ADMIN"})
    @GetMapping("/pending")
    public List<Map<String, Object>> pending() {
        return certService.filter("pending", null, null).stream().map(certService::toCertMap).toList();
    }

    @RequireRole({"GRADUATE", "ACADEMIC", "SUPER_ADMIN"})
    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        CertRecord r = certService.get(id);
        Ctx.Principal p = Ctx.get();
        boolean owner = r.getOwnerId() != null && r.getOwnerId().equals(p.getId());
        if (!owner && !"ACADEMIC".equals(p.getRole()) && !"SUPER_ADMIN".equals(p.getRole())) {
            throw ApiException.forbidden("无权查看他人存证详情");
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("cert", certService.toCertMap(r));
        ChainBlock block = r.getBlockIndex() == null ? null
                : blockRepo.findByBlockIndex(r.getBlockIndex()).orElse(null);
        res.put("block", block == null ? null : certService.toBlockMap(block));
        res.put("versions", certService.versions(r.getCertNo()).stream().map(certService::toCertMap).toList());
        return res;
    }

    @RequireRole("ACADEMIC")
    @PostMapping("/{id}/review")
    public Map<String, Object> review(@PathVariable Long id, @RequestBody Map<String, String> body) {
        CertRecord r = certService.review(id, body.getOrDefault("action", ""), body.get("reason"));
        return Map.of("message", "审核完成，当前状态：" + CertService.statusText(r.getStatus()),
                "record", certService.toCertMap(r));
    }

    @RequireRole({"ACADEMIC", "SUPER_ADMIN"})
    @PostMapping("/{id}/revoke")
    public Map<String, Object> revoke(@PathVariable Long id, @RequestBody Map<String, String> body) {
        CertRecord r = certService.revoke(id, body.get("reason"));
        return Map.of("message", "存证已撤销", "record", certService.toCertMap(r));
    }

    /** 证书更正：生成新版本 */
    @RequireRole({"GRADUATE", "ACADEMIC"})
    @PostMapping("/{id}/correct")
    public Map<String, Object> correct(@PathVariable Long id,
                                       @RequestParam(required = false) String studentName,
                                       @RequestParam(required = false) String studentNo,
                                       @RequestParam(required = false) String major,
                                       @RequestParam(required = false) String degree,
                                       @RequestParam(required = false) String graduateDate,
                                       @RequestParam(required = false) String validUntil,
                                       @RequestParam(value = "file", required = false) MultipartFile file) {
        Ctx.Principal p = Ctx.get();
        User u = userRepo.findById(p.getId()).orElseThrow(() -> ApiException.unauthorized("账号不存在"));
        CertRecord form = new CertRecord();
        form.setStudentName(studentName);
        form.setStudentNo(studentNo);
        form.setMajor(major);
        form.setDegree(degree);
        form.setGraduateDate(graduateDate);
        if (validUntil != null && !validUntil.isBlank()) {
            try {
                form.setValidUntil(java.time.LocalDate.parse(validUntil));
            } catch (Exception e) {
                throw ApiException.badRequest("有效期格式应为 yyyy-MM-dd");
            }
        }
        return certService.correct(id, form, file, u);
    }

    @RequireRole({"GRADUATE", "ACADEMIC", "SUPER_ADMIN"})
    @GetMapping("/{id}/qrcode")
    public ResponseEntity<byte[]> qrcode(@PathVariable Long id) {
        CertRecord r = certService.get(id);
        String url = "http://localhost:5173/verify?certNo=" + r.getCertNo() + "&method=QR";
        byte[] png = pdfQrService.qrPng(url, 480);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.IMAGE_PNG_VALUE)
                .body(png);
    }

    @RequireRole({"GRADUATE", "ACADEMIC", "SUPER_ADMIN"})
    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        CertRecord r = certService.get(id);
        ChainBlock block = r.getBlockIndex() == null ? null
                : blockRepo.findByBlockIndex(r.getBlockIndex()).orElse(null);
        String url = "http://localhost:5173/verify?certNo=" + r.getCertNo();
        byte[] pdf = pdfQrService.certPdf(r, block, url);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=cert-" + r.getCertNo() + ".pdf")
                .body(pdf);
    }

    @RequireRole({"GRADUATE", "ACADEMIC", "SUPER_ADMIN"})
    @GetMapping("/versions/{certNo}")
    public List<Map<String, Object>> versions(@PathVariable String certNo) {
        return certService.versions(certNo).stream().map(certService::toCertMap).toList();
    }

    /** Excel 批量导入 */
    @RequireRole("ACADEMIC")
    @PostMapping("/import")
    public Map<String, Object> importExcel(@RequestParam("file") MultipartFile file) {
        Ctx.Principal p = Ctx.get();
        User u = userRepo.findById(p.getId()).orElseThrow(() -> ApiException.unauthorized("账号不存在"));
        return importService.importExcel(file, u);
    }

    @RequireRole("ACADEMIC")
    @GetMapping("/import/template")
    public ResponseEntity<byte[]> template() {
        byte[] xlsx = importService.template();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=cert-import-template.xlsx")
                .body(xlsx);
    }

    /** 校验历史 */
    @RequireRole({"GRADUATE", "ACADEMIC", "EMPLOYER", "SUPER_ADMIN"})
    @GetMapping("/verify-logs")
    public List<Map<String, Object>> verifyLogs(@RequestParam(required = false) String scope) {
        Ctx.Principal p = Ctx.get();
        List<VerifyLog> list = ("all".equals(scope) && ("ACADEMIC".equals(p.getRole()) || "SUPER_ADMIN".equals(p.getRole())))
                ? verifyLogRepo.findAllByOrderByIdDesc()
                : verifyLogRepo.findByVerifierOrderByIdDesc(p.getUsername());
        return list.stream().limit(200).map(v -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", v.getId());
            m.put("certNo", v.getCertNo());
            m.put("method", v.getMethod());
            m.put("result", v.getResult());
            m.put("verifier", v.getVerifier());
            m.put("verifierRole", v.getVerifierRole());
            m.put("ip", v.getIp());
            m.put("summary", v.getSummary());
            m.put("certId", v.getCertId());
            m.put("createdAt", v.getCreatedAt() == null ? null
                    : v.getCreatedAt().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            return m;
        }).toList();
    }
}
