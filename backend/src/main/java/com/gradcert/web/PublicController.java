package com.gradcert.web;

import com.gradcert.security.PublicApi;
import com.gradcert.service.CertService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/** 公开校验接口：无需登录 */
@PublicApi
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final CertService certService;

    @GetMapping("/verify")
    public Map<String, Object> verifyByNo(@RequestParam String certNo,
                                          @RequestParam(defaultValue = "CERT_NO") String method) {
        return certService.verifyByNo(certNo.trim(), method);
    }

    @GetMapping("/verify/hash")
    public Map<String, Object> verifyByHash(@RequestParam String hash) {
        return certService.verifyByChainHash(hash.trim(), "CHAIN_HASH");
    }

    @PostMapping("/verify/file")
    public Map<String, Object> verifyByFile(@RequestParam("file") MultipartFile file) {
        return certService.verifyByFile(file, "FILE_HASH");
    }

    @GetMapping("/stats")
    public Map<String, Object> publicStats() {
        return Map.of(
                "message", "公开校验服务运行中",
                "algorithm", "SHA-256(index + prevHash + timestamp + data)",
                "methods", List.of("证书编号", "二维码", "链上哈希", "文件哈希")
        );
    }
}
