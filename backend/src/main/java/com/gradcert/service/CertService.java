package com.gradcert.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gradcert.common.ApiException;
import com.gradcert.model.CertRecord;
import com.gradcert.model.ChainBlock;
import com.gradcert.model.Message;
import com.gradcert.model.User;
import com.gradcert.model.VerifyLog;
import com.gradcert.repo.CertRecordRepository;
import com.gradcert.repo.ChainBlockRepository;
import com.gradcert.repo.MessageRepository;
import com.gradcert.repo.VerifyLogRepository;
import com.gradcert.security.Ctx;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CertService {

    private final CertRecordRepository certRepo;
    private final ChainBlockRepository blockRepo;
    private final MessageRepository msgRepo;
    private final VerifyLogRepository verifyLogRepo;
    private final ChainService chainService;
    private final AuditService audit;
    private final ObjectMapper om;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    @Value("${app.public-base-url:http://localhost:5173}")
    private String publicBaseUrl;

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /* ============================ 存证申请 ============================ */

    @Transactional
    public Map<String, Object> submit(CertRecord form, MultipartFile file, User owner) {
        if (form.getCertNo() == null || form.getCertNo().isBlank()) {
            throw ApiException.badRequest("证书编号不能为空");
        }
        certRepo.findByCertNo(form.getCertNo().trim()).ifPresent(r -> {
            throw ApiException.badRequest("证书编号【" + form.getCertNo() + "】已存在，如需修改请使用证书更正功能");
        });
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("请上传毕业证照片或 PDF 扫描件");
        }

        String fileHash = hashFile(file);
        String path = storeFile(file);

        CertRecord r = new CertRecord();
        r.setCertNo(form.getCertNo().trim());
        r.setStudentName(form.getStudentName());
        r.setStudentNo(form.getStudentNo());
        r.setMajor(form.getMajor());
        r.setDegree(form.getDegree());
        r.setGraduateDate(form.getGraduateDate());
        r.setValidUntil(form.getValidUntil());
        r.setFilePath(path);
        r.setFileName(file.getOriginalFilename());
        r.setFileHash(fileHash);
        r.setStatus("pending");
        r.setVersion(1);
        r.setOwnerId(owner.getId());
        r.setOwnerName(owner.getRealName());
        r.setCreatedAt(LocalDateTime.now());
        r.setUpdatedAt(LocalDateTime.now());
        r = certRepo.save(r);

        String data = buildData(r);
        ChainBlock block = chainService.append(data, r.getId(), r.getCertNo(), owner.getUsername());
        r.setBlockIndex(block.getBlockIndex());
        r.setChainHash(block.getHash());
        r.setUpdatedAt(LocalDateTime.now());
        certRepo.save(r);

        notify(r.getOwnerId(), "存证提交成功", "证书【" + r.getCertNo() + "】已提交，区块高度 " + block.getBlockIndex()
                + "，哈希 " + shortHash(block.getHash()) + "，等待教务处审核。", "REVIEW", r.getId());
        audit.log("提交存证", r.getCertNo(), "毕业生提交存证申请，生成区块 #" + block.getBlockIndex());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("record", r);
        res.put("block", block);
        res.put("consensus", parseConsensus(block.getConsensus()));
        res.put("hash", block.getHash());
        res.put("blockIndex", block.getBlockIndex());
        res.put("message", "存证已上链，等待教务处审核");
        return res;
    }

    /* ============================ 审核 ============================ */

    @Transactional
    public CertRecord review(Long id, String action, String reason) {
        CertRecord r = get(id);
        if ("approved".equals(r.getStatus())) {
            throw ApiException.badRequest("该存证已审核通过，请勿重复操作");
        }
        if ("revoked".equals(r.getStatus())) {
            throw ApiException.badRequest("该存证已被撤销，无法再次审核");
        }
        if ("approve".equals(action)) {
            r.setStatus("approved");
            r.setRejectReason(null);
            notify(r.getOwnerId(), "存证审核通过",
                    "恭喜！证书【" + r.getCertNo() + "】已通过教务处审核，可对外出示校验。", "REVIEW", r.getId());
            audit.log("审核通过", r.getCertNo(), "教务处审核通过证书 " + r.getCertNo());
        } else if ("reject".equals(action)) {
            if (reason == null || reason.isBlank()) {
                throw ApiException.badRequest("驳回必须填写原因");
            }
            r.setStatus("rejected");
            r.setRejectReason(reason);
            notify(r.getOwnerId(), "存证被驳回",
                    "证书【" + r.getCertNo() + "】审核未通过，原因：" + reason + "。请修正后重新提交。", "REVIEW", r.getId());
            audit.log("审核驳回", r.getCertNo(), "驳回原因：" + reason);
        } else {
            throw ApiException.badRequest("未知的审核动作");
        }
        r.setUpdatedAt(LocalDateTime.now());
        return certRepo.save(r);
    }

    @Transactional
    public CertRecord revoke(Long id, String reason) {
        CertRecord r = get(id);
        r.setStatus("revoked");
        r.setRevokeReason(reason);
        r.setUpdatedAt(LocalDateTime.now());
        notify(r.getOwnerId(), "存证被撤销",
                "证书【" + r.getCertNo() + "】已被撤销，原因：" + (reason == null ? "未填写" : reason), "REVIEW", r.getId());
        audit.log("撤销存证", r.getCertNo(), "撤销原因：" + reason);
        return certRepo.save(r);
    }

    /* ============================ 证书更正（版本） ============================ */

    @Transactional
    public Map<String, Object> correct(Long id, CertRecord form, MultipartFile file, User operator) {
        CertRecord old = get(id);
        CertRecord r = new CertRecord();
        r.setCertNo(old.getCertNo());
        r.setStudentName(notBlank(form.getStudentName(), old.getStudentName()));
        r.setStudentNo(notBlank(form.getStudentNo(), old.getStudentNo()));
        r.setMajor(notBlank(form.getMajor(), old.getMajor()));
        r.setDegree(notBlank(form.getDegree(), old.getDegree()));
        r.setGraduateDate(notBlank(form.getGraduateDate(), old.getGraduateDate()));
        r.setValidUntil(form.getValidUntil() == null ? old.getValidUntil() : form.getValidUntil());
        r.setVersion(old.getVersion() + 1);
        r.setPrevVersionId(old.getId());
        r.setOwnerId(old.getOwnerId());
        r.setOwnerName(old.getOwnerName());
        r.setStatus("pending");
        r.setCreatedAt(LocalDateTime.now());
        r.setUpdatedAt(LocalDateTime.now());

        if (file != null && !file.isEmpty()) {
            r.setFilePath(storeFile(file));
            r.setFileName(file.getOriginalFilename());
            r.setFileHash(hashFile(file));
        } else {
            r.setFilePath(old.getFilePath());
            r.setFileName(old.getFileName());
            r.setFileHash(old.getFileHash());
        }
        r = certRepo.save(r);

        ChainBlock block = chainService.append(buildData(r), r.getId(), r.getCertNo(), operator.getUsername());
        r.setBlockIndex(block.getBlockIndex());
        r.setChainHash(block.getHash());
        certRepo.save(r);

        notify(old.getOwnerId(), "证书已更正",
                "证书【" + r.getCertNo() + "】已生成 V" + r.getVersion() + " 版本，旧版本 V" + old.getVersion()
                        + " 仍保留可查，新版本等待审核。", "SYSTEM", r.getId());
        audit.log("证书更正", r.getCertNo(), "生成 V" + r.getVersion() + " 版本，旧版本 ID=" + old.getId());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("record", r);
        res.put("oldVersion", old);
        res.put("block", block);
        res.put("message", "已生成 V" + r.getVersion() + " 版本，历史版本保留");
        return res;
    }

    public List<CertRecord> versions(String certNo) {
        return certRepo.findAllByOrderByIdDesc().stream()
                .filter(c -> certNo.equals(c.getCertNo()))
                .toList();
    }

    /* ============================ 校验 ============================ */

    public Map<String, Object> verifyByNo(String certNo, String method) {
        CertRecord r = certRepo.findFirstByCertNoOrderByVersionDesc(certNo).orElse(null);
        return buildVerify(r, method, null, null);
    }

    public Map<String, Object> verifyByChainHash(String hash, String method) {
        ChainBlock block = blockRepo.findAllByOrderByBlockIndexAsc().stream()
                .filter(b -> hash.equalsIgnoreCase(b.getHash()))
                .findFirst().orElse(null);
        if (block == null) {
            return buildVerify(null, method, null, null);
        }
        CertRecord r = certRepo.findFirstByCertNoOrderByVersionDesc(block.getCertNo()).orElse(null);
        return buildVerify(r, method, null, null);
    }

    public Map<String, Object> verifyByFile(MultipartFile file, String method) {
        String hash = hashFile(file);
        List<CertRecord> list = certRepo.findByFileHash(hash);
        CertRecord r = list.stream()
                .filter(c -> "approved".equals(c.getStatus()))
                .findFirst()
                .orElse(list.isEmpty() ? null : list.get(0));
        return buildVerify(r, method, hash, null);
    }

    private Map<String, Object> buildVerify(CertRecord r, String method, String providedFileHash, String extra) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("method", method);
        res.put("verifiedAt", LocalDateTime.now().format(TS));

        if (r == null) {
            res.put("found", false);
            res.put("valid", false);
            res.put("message", providedFileHash == null
                    ? "未查询到对应的存证记录，请确认编号或哈希是否正确"
                    : "该文件的哈希未在链上找到对应存证，可能不是本校签发的毕业证");
            writeVerifyLog(null, method, "NOT_FOUND", res.get("message").toString(), null);
            return res;
        }

        res.put("found", true);
        ChainBlock block = r.getBlockIndex() == null ? null
                : blockRepo.findByBlockIndex(r.getBlockIndex()).orElse(null);

        boolean hashMatch = true;
        String calcHash = null;
        if (block != null) {
            calcHash = CryptoUtil.blockHash(block.getBlockIndex(), block.getPrevHash(), block.getTimestamp(), block.getData());
            hashMatch = calcHash.equals(block.getHash());
        }
        boolean fileMatch = providedFileHash == null || providedFileHash.equalsIgnoreCase(r.getFileHash());
        boolean expired = r.getValidUntil() != null && r.getValidUntil().isBefore(LocalDate.now());
        boolean statusOk = "approved".equals(r.getStatus());

        String message;
        boolean valid = false;
        if ("pending".equals(r.getStatus())) {
            message = "该证书存证仍处于待审核状态，暂不能作为有效证明";
        } else if ("rejected".equals(r.getStatus())) {
            message = "该证书存证已被教务处驳回" + (r.getRejectReason() == null ? "" : "：" + r.getRejectReason());
        } else if ("revoked".equals(r.getStatus())) {
            message = "该证书已被撤销" + (r.getRevokeReason() == null ? "" : "：" + r.getRevokeReason());
        } else if (expired) {
            message = "该证书已超过有效期（" + r.getValidUntil() + "），请以最新版本为准";
        } else if (!hashMatch) {
            message = "链上数据校验失败，记录可能已被篡改";
        } else if (!fileMatch) {
            message = "文件哈希与链上存证不一致，该文件疑似被替换";
        } else {
            valid = true;
            message = "证书真实有效，链上存证校验通过";
        }

        res.put("valid", valid);
        res.put("message", message);
        res.put("cert", toCertMap(r));
        res.put("block", block == null ? null : toBlockMap(block));
        res.put("integrity", chainService.integritySimple());
        res.put("evidence", evidenceMap(r, block, calcHash, hashMatch, fileMatch, providedFileHash));

        writeVerifyLog(r.getCertNo(), method, valid ? "VALID" : "INVALID", message, r.getId());
        return res;
    }

    private Map<String, Object> evidenceMap(CertRecord r, ChainBlock block, String calcHash,
                                            boolean hashMatch, boolean fileMatch, String provided) {
        Map<String, Object> e = new LinkedHashMap<>();
        e.put("algorithm", "SHA-256");
        e.put("rule", "hash = SHA-256(index + prevHash + timestamp + data)");
        e.put("certNo", r.getCertNo());
        e.put("fileHashOnChain", r.getFileHash());
        e.put("fileHashProvided", provided);
        e.put("fileMatch", fileMatch);
        e.put("blockIndex", r.getBlockIndex());
        e.put("timestamp", block == null ? null : block.getTimestamp());
        e.put("timestampText", block == null ? null
                : java.time.Instant.ofEpochMilli(block.getTimestamp()).atZone(java.time.ZoneId.systemDefault()).format(TS));
        e.put("prevHash", block == null ? null : block.getPrevHash());
        e.put("storedHash", block == null ? null : block.getHash());
        e.put("calcHash", calcHash);
        e.put("hashMatch", hashMatch);
        e.put("chainHeight", chainService.height());
        e.put("consensus", block == null ? List.of() : parseConsensus(block.getConsensus()));
        return e;
    }

    private void writeVerifyLog(String certNo, String method, String result, String summary, Long certId) {
        VerifyLog log = new VerifyLog();
        Ctx.Principal p = Ctx.get();
        log.setCertNo(certNo);
        log.setMethod(method);
        log.setResult(result);
        log.setVerifier(p == null ? "匿名访客" : p.getUsername());
        log.setVerifierRole(p == null ? "GUEST" : p.getRole());
        log.setIp(AuditService.currentIp());
        log.setSummary(summary);
        log.setCertId(certId);
        verifyLogRepo.save(log);
    }

    /* ============================ 数据组装 ============================ */

    public String buildData(CertRecord c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("certNo", c.getCertNo());
        m.put("studentName", c.getStudentName());
        m.put("studentNo", c.getStudentNo());
        m.put("major", c.getMajor());
        m.put("degree", c.getDegree());
        m.put("graduateDate", c.getGraduateDate());
        m.put("fileHash", c.getFileHash());
        m.put("version", c.getVersion());
        m.put("issuer", "石家庄信息工程职业学院");
        try {
            return om.writeValueAsString(m);
        } catch (Exception e) {
            throw new IllegalStateException("存证数据序列化失败", e);
        }
    }

    public Map<String, Object> toCertMap(CertRecord c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("certNo", c.getCertNo());
        m.put("studentName", c.getStudentName());
        m.put("studentNo", c.getStudentNo());
        m.put("major", c.getMajor());
        m.put("degree", c.getDegree());
        m.put("graduateDate", c.getGraduateDate());
        m.put("fileName", c.getFileName());
        m.put("filePath", c.getFilePath());
        m.put("fileHash", c.getFileHash());
        m.put("status", c.getStatus());
        m.put("statusText", statusText(c.getStatus()));
        m.put("rejectReason", c.getRejectReason());
        m.put("revokeReason", c.getRevokeReason());
        m.put("version", c.getVersion());
        m.put("prevVersionId", c.getPrevVersionId());
        m.put("validUntil", c.getValidUntil() == null ? null : c.getValidUntil().toString());
        m.put("expired", c.getValidUntil() != null && c.getValidUntil().isBefore(LocalDate.now()));
        m.put("ownerId", c.getOwnerId());
        m.put("ownerName", c.getOwnerName());
        m.put("blockIndex", c.getBlockIndex());
        m.put("chainHash", c.getChainHash());
        m.put("createdAt", c.getCreatedAt() == null ? null : c.getCreatedAt().format(TS));
        m.put("updatedAt", c.getUpdatedAt() == null ? null : c.getUpdatedAt().format(TS));
        m.put("verifyUrl", publicBaseUrl + "/verify?certNo=" + c.getCertNo());
        return m;
    }

    public Map<String, Object> toBlockMap(ChainBlock b) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("index", b.getBlockIndex());
        m.put("prevHash", b.getPrevHash());
        m.put("timestamp", b.getTimestamp());
        m.put("timestampText", java.time.Instant.ofEpochMilli(b.getTimestamp())
                .atZone(java.time.ZoneId.systemDefault()).format(TS));
        m.put("data", b.getData());
        m.put("hash", b.getHash());
        m.put("certNo", b.getCertNo());
        m.put("certId", b.getCertId());
        m.put("operator", b.getOperator());
        m.put("tampered", b.getOriginalData() != null);
        m.put("consensus", parseConsensus(b.getConsensus()));
        m.put("calcHash", CryptoUtil.blockHash(b.getBlockIndex(), b.getPrevHash(), b.getTimestamp(), b.getData()));
        m.put("hashOk", CryptoUtil.blockHash(b.getBlockIndex(), b.getPrevHash(), b.getTimestamp(), b.getData())
                .equals(b.getHash()));
        return m;
    }

    public List<Map<String, Object>> parseConsensus(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return om.readValue(json, List.class);
        } catch (Exception e) {
            return List.of();
        }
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

    public static String shortHash(String h) {
        if (h == null) return "-";
        return h.length() <= 16 ? h : h.substring(0, 8) + "..." + h.substring(h.length() - 8);
    }

    public CertRecord get(Long id) {
        return certRepo.findById(id).orElseThrow(() -> ApiException.notFound("存证记录不存在"));
    }

    public void notify(Long userId, String title, String content, String type, Long certId) {
        if (userId == null) return;
        Message m = new Message();
        m.setUserId(userId);
        m.setTitle(title);
        m.setContent(content);
        m.setType(type);
        m.setCertId(certId);
        msgRepo.save(m);
    }

    public String hashFile(MultipartFile file) {
        try {
            return CryptoUtil.sha256Hex(file.getBytes());
        } catch (Exception e) {
            throw ApiException.badRequest("文件读取失败：" + e.getMessage());
        }
    }

    public String storeFile(MultipartFile file) {
        try {
            String original = file.getOriginalFilename() == null ? "upload" : file.getOriginalFilename();
            String ext = original.contains(".") ? original.substring(original.lastIndexOf('.')) : "";
            String name = UUID.randomUUID().toString().replace("-", "") + ext.toLowerCase();
            Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Path target = dir.resolve(name);
            file.transferTo(target.toFile());
            return "/uploads/" + name;
        } catch (Exception e) {
            throw ApiException.badRequest("文件保存失败：" + e.getMessage());
        }
    }

    private String notBlank(String v, String def) {
        return v == null || v.isBlank() ? def : v;
    }

    public List<CertRecord> filter(String status, String keyword, Long ownerId) {
        List<CertRecord> list = new ArrayList<>(certRepo.findAllByOrderByIdDesc());
        return list.stream()
                .filter(c -> ownerId == null || ownerId.equals(c.getOwnerId()))
                .filter(c -> status == null || status.isBlank() || status.equals(c.getStatus()))
                .filter(c -> keyword == null || keyword.isBlank()
                        || (c.getCertNo() != null && c.getCertNo().contains(keyword))
                        || (c.getStudentName() != null && c.getStudentName().contains(keyword))
                        || (c.getStudentNo() != null && c.getStudentNo().contains(keyword)))
                .toList();
    }
}
