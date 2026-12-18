package com.gradcert.web;

import com.gradcert.model.ChainBlock;
import com.gradcert.repo.ChainBlockRepository;
import com.gradcert.security.RequireRole;
import com.gradcert.service.CertService;
import com.gradcert.service.ChainService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chain")
@RequiredArgsConstructor
public class ChainController {

    private final ChainService chainService;
    private final CertService certService;
    private final ChainBlockRepository blockRepo;

    /** 区块列表（任意登录角色可浏览） */
    @RequireRole
    @GetMapping("/blocks")
    public Map<String, Object> blocks() {
        List<ChainBlock> list = chainService.all();
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("height", list.size());
        res.put("blocks", list.stream().map(certService::toBlockMap).toList());
        res.put("integrity", chainService.integritySimple());
        return res;
    }

    @RequireRole
    @GetMapping("/blocks/{index}")
    public Map<String, Object> block(@PathVariable Long index) {
        ChainBlock b = blockRepo.findByBlockIndex(index).orElse(null);
        if (b == null) {
            throw com.gradcert.common.ApiException.notFound("区块不存在");
        }
        return certService.toBlockMap(b);
    }

    /** 校验链完整性 */
    @RequireRole({"ACADEMIC", "SUPER_ADMIN"})
    @PostMapping("/integrity")
    public Map<String, Object> integrity() {
        return chainService.integrity();
    }

    /** 模拟篡改 */
    @RequireRole({"ACADEMIC", "SUPER_ADMIN"})
    @PostMapping("/tamper")
    public Map<String, Object> tamper(@RequestBody Map<String, Object> body) {
        long index = body.get("index") == null ? 1 : Long.parseLong(String.valueOf(body.get("index")));
        Map<String, Object> res = chainService.tamper(index);
        res.put("integrity", chainService.integritySimple());
        return res;
    }

    /** 恢复数据 */
    @RequireRole({"ACADEMIC", "SUPER_ADMIN"})
    @PostMapping("/restore")
    public Map<String, Object> restore(@RequestBody Map<String, Object> body) {
        Map<String, Object> res;
        if (body.get("index") == null) {
            res = chainService.restoreAll();
        } else {
            res = chainService.restore(Long.parseLong(String.valueOf(body.get("index"))));
        }
        res.put("integrity", chainService.integritySimple());
        return res;
    }

    /** 三节点共识演练（不写入链） */
    @RequireRole({"ACADEMIC", "SUPER_ADMIN"})
    @PostMapping("/consensus")
    public Map<String, Object> consensus(@RequestBody Map<String, Object> body) {
        return chainService.simulateConsensus(body);
    }

    /** 最近一次存证的三节点投票 */
    @RequireRole
    @GetMapping("/consensus/latest")
    public Map<String, Object> latestConsensus() {
        ChainBlock b = blockRepo.findFirstByOrderByBlockIndexDesc().orElse(null);
        Map<String, Object> res = new LinkedHashMap<>();
        if (b == null) {
            res.put("nodes", List.of());
            return res;
        }
        res.put("blockIndex", b.getBlockIndex());
        res.put("hash", b.getHash());
        res.put("certNo", b.getCertNo());
        res.put("timestamp", b.getTimestamp());
        res.put("nodes", certService.parseConsensus(b.getConsensus()));
        return res;
    }
}
