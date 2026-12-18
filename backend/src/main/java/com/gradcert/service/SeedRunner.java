package com.gradcert.service;

import com.gradcert.model.CertRecord;
import com.gradcert.model.ChainBlock;
import com.gradcert.model.User;
import com.gradcert.model.VerifyLog;
import com.gradcert.repo.CertRecordRepository;
import com.gradcert.repo.ChainBlockRepository;
import com.gradcert.repo.MessageRepository;
import com.gradcert.repo.UserRepository;
import com.gradcert.repo.VerifyLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SeedRunner implements CommandLineRunner {

    private final UserRepository userRepo;
    private final CertRecordRepository certRepo;
    private final ChainBlockRepository blockRepo;
    private final MessageRepository msgRepo;
    private final VerifyLogRepository verifyLogRepo;
    private final ChainService chainService;
    private final CertService certService;
    private final BCryptPasswordEncoder encoder;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    @Override
    public void run(String... args) {
        if (userRepo.count() > 0) {
            return;
        }
        // 1. 创世区块
        chainService.genesis();

        // 2. 四类角色账号
        User graduate = user("graduate", "张明", "GRADUATE", "2024010101", "信息工程系");
        User graduate2 = user("graduate2", "李思", "GRADUATE", "2024010102", "信息工程系");
        user("admin", "王雅文", "ACADEMIC", null, "教务处");
        user("employer", "刘洋", "EMPLOYER", null, "石家庄软通动力信息技术有限公司");
        user("superadmin", "系统管理员", "SUPER_ADMIN", null, "信息中心");

        // 3. 示例存证数据
        seedCert(graduate, "XHXX-2024-BC-0001", "张明", "2024010101", "区块链技术应用", "专科",
                "2024-06-30", "approved", LocalDate.of(2029, 6, 30), true);
        seedCert(graduate2, "XHXX-2024-BC-0002", "李思", "2024010102", "区块链技术应用", "专科",
                "2024-06-30", "approved", LocalDate.of(2029, 6, 30), true);
        seedCert(null, "XHXX-2023-BC-0088", "王浩", "2023010188", "计算机网络技术", "专科",
                "2023-06-30", "approved", LocalDate.now().plusDays(18), false);
        seedCert(graduate2, "XHXX-2024-BC-0003", "赵敏", "2024010103", "区块链技术应用", "专科",
                "2024-06-30", "pending", LocalDate.of(2029, 6, 30), true);
        CertRecord rejected = seedCert(graduate, "XHXX-2024-BC-0004", "陈晨", "2024010104", "软件技术", "专科",
                "2024-06-30", "rejected", LocalDate.of(2029, 6, 30), false);
        rejected.setRejectReason("毕业证照片模糊，关键信息不可辨认，请重新上传清晰扫描件");
        certRepo.save(rejected);

        // 4. 示例校验记录
        for (int i = 0; i < 6; i++) {
            VerifyLog v = new VerifyLog();
            v.setCertNo(i % 3 == 0 ? "XHXX-2024-BC-0001" : "XHXX-2024-BC-0002");
            v.setMethod(new String[]{"CERT_NO", "QR", "CHAIN_HASH", "FILE_HASH"}[i % 4]);
            v.setResult(i == 5 ? "NOT_FOUND" : "VALID");
            v.setVerifier(i % 2 == 0 ? "employer" : "匿名访客");
            v.setVerifierRole(i % 2 == 0 ? "EMPLOYER" : "GUEST");
            v.setIp("192.168.10." + (20 + i));
            v.setSummary(i == 5 ? "未查询到对应的存证记录" : "证书真实有效，链上存证校验通过");
            v.setCreatedAt(LocalDateTime.now().minusHours(i * 5L));
            verifyLogRepo.save(v);
        }

        System.out.println("✅ 初始化完成：账号 graduate / admin / employer / superadmin，密码均为 123456");
    }

    private User user(String username, String realName, String role, String studentNo, String college) {
        User u = new User();
        u.setUsername(username);
        u.setPassword(encoder.encode("123456"));
        u.setRealName(realName);
        u.setRole(role);
        u.setStudentNo(studentNo);
        u.setCollege(college);
        u.setCreatedAt(LocalDateTime.now());
        return userRepo.save(u);
    }

    private CertRecord seedCert(User owner, String certNo, String name, String studentNo, String major,
                                String degree, String graduateDate, String status, LocalDate validUntil,
                                boolean withFile) {
        CertRecord r = new CertRecord();
        r.setCertNo(certNo);
        r.setStudentName(name);
        r.setStudentNo(studentNo);
        r.setMajor(major);
        r.setDegree(degree);
        r.setGraduateDate(graduateDate);
        r.setValidUntil(validUntil);
        r.setStatus(status);
        r.setVersion(1);
        r.setOwnerId(owner == null ? null : owner.getId());
        r.setOwnerName(owner == null ? name : owner.getRealName());
        r.setCreatedAt(LocalDateTime.now().minusDays(3));
        r.setUpdatedAt(LocalDateTime.now().minusDays(2));

        if (withFile) {
            try {
                String fileName = UUID.randomUUID().toString().replace("-", "") + ".png";
                Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
                Files.createDirectories(dir);
                Path target = dir.resolve(fileName);
                byte[] png = sampleImage(name, certNo, major);
                Files.write(target, png);
                r.setFilePath("/uploads/" + fileName);
                r.setFileName(certNo + "-" + name + "-毕业证.png");
                r.setFileHash(CryptoUtil.sha256Hex(png));
            } catch (Exception e) {
                r.setFilePath(null);
                r.setFileName("示例文件");
                r.setFileHash(CryptoUtil.sha256Hex(certNo + studentNo + "seed"));
            }
        } else {
            r.setFileName("示例文件（种子数据）");
            r.setFileHash(CryptoUtil.sha256Hex(certNo + "|" + studentNo + "|seed"));
        }
        r = certRepo.save(r);

        ChainBlock b = chainService.append(certService.buildData(r), r.getId(), r.getCertNo(), "SYSTEM");
        r.setBlockIndex(b.getBlockIndex());
        r.setChainHash(b.getHash());
        certRepo.save(r);

        if (owner != null) {
            certService.notify(owner.getId(), "存证审核通过",
                    "证书【" + certNo + "】已通过教务处审核，可对外出示校验。", "REVIEW", r.getId());
        }
        return r;
    }

    /** 生成一张示例毕业证图片，便于演示文件哈希校验 */
    private byte[] sampleImage(String name, String certNo, String major) throws Exception {
        int w = 900, h = 620;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        GradientPaint gp = new GradientPaint(0, 0, new Color(252, 250, 246), w, h, new Color(238, 243, 250));
        g.setPaint(gp);
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(198, 168, 110));
        g.setStroke(new BasicStroke(3));
        g.drawRect(28, 28, w - 56, h - 56);
        g.setStroke(new BasicStroke(1));
        g.drawRect(38, 38, w - 76, h - 76);

        g.setColor(new Color(30, 42, 60));
        g.setFont(new Font("Microsoft YaHei", Font.BOLD, 42));
        drawCenter(g, "毕 业 证 书", w, 150);
        g.setFont(new Font("Microsoft YaHei", Font.PLAIN, 20));
        g.setColor(new Color(90, 100, 115));
        drawCenter(g, "石家庄信息工程职业学院", w, 200);

        g.setFont(new Font("Microsoft YaHei", Font.PLAIN, 22));
        g.setColor(new Color(30, 42, 60));
        g.drawString("姓名：" + name, 130, 300);
        g.drawString("专业：" + major, 130, 355);
        g.drawString("证书编号：" + certNo, 130, 410);
        g.drawString("毕业时间：2024 年 6 月 30 日", 130, 465);

        g.setColor(new Color(150, 158, 170));
        g.setFont(new Font("Microsoft YaHei", Font.PLAIN, 16));
        g.drawString("本图片为系统演示示例文件，仅用于文件哈希校验演示", 130, 540);
        g.dispose();

        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    private void drawCenter(Graphics2D g, String text, int width, int y) {
        int tw = g.getFontMetrics().stringWidth(text);
        g.drawString(text, (width - tw) / 2, y);
    }
}
