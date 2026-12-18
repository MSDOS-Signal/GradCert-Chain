package com.gradcert.web;

import com.gradcert.model.AuditLog;
import com.gradcert.model.CertRecord;
import com.gradcert.repo.AuditLogRepository;
import com.gradcert.repo.CertRecordRepository;
import com.gradcert.repo.UserRepository;
import com.gradcert.repo.VerifyLogRepository;
import com.gradcert.security.RequireRole;
import com.gradcert.service.ChainService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final CertRecordRepository certRepo;
    private final UserRepository userRepo;
    private final VerifyLogRepository verifyLogRepo;
    private final AuditLogRepository auditRepo;
    private final ChainService chainService;

    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("MM-dd");

    @RequireRole({"ACADEMIC", "SUPER_ADMIN"})
    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        List<CertRecord> all = certRepo.findAll();
        Map<String, Object> res = new LinkedHashMap<>();

        long pending = all.stream().filter(c -> "pending".equals(c.getStatus())).count();
        long approved = all.stream().filter(c -> "approved".equals(c.getStatus())).count();
        long rejected = all.stream().filter(c -> "rejected".equals(c.getStatus())).count();
        long revoked = all.stream().filter(c -> "revoked".equals(c.getStatus())).count();

        res.put("total", all.size());
        res.put("pending", pending);
        res.put("approved", approved);
        res.put("rejected", rejected);
        res.put("revoked", revoked);
        res.put("chainHeight", chainService.height());
        res.put("userCount", userRepo.count());
        res.put("verifyCount", verifyLogRepo.count());
        res.put("validVerify", verifyLogRepo.countByResult("VALID"));
        res.put("invalidVerify", verifyLogRepo.countByResult("INVALID") + verifyLogRepo.countByResult("NOT_FOUND"));
        res.put("integrity", chainService.integritySimple());

        // 状态分布
        List<Map<String, Object>> statusPie = new ArrayList<>();
        statusPie.add(Map.of("name", "待审核", "value", pending));
        statusPie.add(Map.of("name", "已生效", "value", approved));
        statusPie.add(Map.of("name", "已驳回", "value", rejected));
        statusPie.add(Map.of("name", "已撤销", "value", revoked));
        res.put("statusPie", statusPie);

        // 近 7 天存证趋势
        List<String> days = new ArrayList<>();
        List<Long> counts = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            days.add(d.format(D));
            counts.add(all.stream()
                    .filter(c -> c.getCreatedAt() != null && c.getCreatedAt().toLocalDate().equals(d))
                    .count());
        }
        res.put("trendDays", days);
        res.put("trendCounts", counts);

        // 校验方式分布
        long byNo = verifyLogRepo.findAll().stream().filter(v -> "CERT_NO".equals(v.getMethod())).count();
        long byQr = verifyLogRepo.findAll().stream().filter(v -> "QR".equals(v.getMethod())).count();
        long byHash = verifyLogRepo.findAll().stream().filter(v -> "CHAIN_HASH".equals(v.getMethod())).count();
        long byFile = verifyLogRepo.findAll().stream().filter(v -> "FILE_HASH".equals(v.getMethod())).count();
        List<Map<String, Object>> methodBar = List.of(
                Map.of("name", "证书编号", "value", byNo),
                Map.of("name", "扫码校验", "value", byQr),
                Map.of("name", "链上哈希", "value", byHash),
                Map.of("name", "文件哈希", "value", byFile)
        );
        res.put("methodBar", methodBar);

        // 角色分布
        List<Map<String, Object>> rolePie = List.of(
                Map.of("name", "毕业生", "value", userRepo.countByRole("GRADUATE")),
                Map.of("name", "教务处", "value", userRepo.countByRole("ACADEMIC")),
                Map.of("name", "用人单位", "value", userRepo.countByRole("EMPLOYER")),
                Map.of("name", "超级管理员", "value", userRepo.countByRole("SUPER_ADMIN"))
        );
        res.put("rolePie", rolePie);

        // 到期提醒（30 天内）
        LocalDate today = LocalDate.now();
        List<Map<String, Object>> expiring = all.stream()
                .filter(c -> c.getValidUntil() != null)
                .filter(c -> !c.getValidUntil().isBefore(today))
                .filter(c -> c.getValidUntil().isBefore(today.plusDays(30)))
                .sorted((a, b) -> a.getValidUntil().compareTo(b.getValidUntil()))
                .limit(8)
                .map(c -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", c.getId());
                    m.put("certNo", c.getCertNo());
                    m.put("studentName", c.getStudentName());
                    m.put("validUntil", c.getValidUntil().toString());
                    m.put("daysLeft", java.time.temporal.ChronoUnit.DAYS.between(today, c.getValidUntil()));
                    return m;
                }).toList();
        res.put("expiring", expiring);

        // 最近审计日志
        List<Map<String, Object>> recent = auditRepo.findAllByOrderByIdDesc().stream().limit(8).map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("username", a.getUsername());
            m.put("role", a.getRole());
            m.put("action", a.getAction());
            m.put("target", a.getTarget());
            m.put("createdAt", a.getCreatedAt() == null ? null
                    : a.getCreatedAt().format(DateTimeFormatter.ofPattern("MM-dd HH:mm")));
            return m;
        }).toList();
        res.put("recentAudit", recent);
        return res;
    }

    @RequireRole("SUPER_ADMIN")
    @GetMapping("/logs")
    public List<Map<String, Object>> logs() {
        return auditRepo.findAllByOrderByIdDesc().stream().limit(300).map((AuditLog a) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("username", a.getUsername());
            m.put("role", a.getRole());
            m.put("roleText", AuthController.roleText(a.getRole()));
            m.put("action", a.getAction());
            m.put("target", a.getTarget());
            m.put("detail", a.getDetail());
            m.put("ip", a.getIp());
            m.put("createdAt", a.getCreatedAt() == null ? null
                    : a.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            return m;
        }).toList();
    }
}
