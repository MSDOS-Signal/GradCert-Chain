package com.gradcert.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gradcert.common.ApiException;
import com.gradcert.model.ChainBlock;
import com.gradcert.repo.ChainBlockRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class ChainService {

    private final ChainBlockRepository blockRepo;
    private final ObjectMapper om;

    public static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String[] NODES = {"节点 A · 教务处", "节点 B · 校级联盟", "节点 C · 学信节点"};

    public List<ChainBlock> all() {
        return blockRepo.findAllByOrderByBlockIndexAsc();
    }

    public long height() {
        return blockRepo.count();
    }

    /** 追加区块：三个模拟节点依次验证，2/3 通过后写入 */
    @Transactional
    public ChainBlock append(String dataJson, Long certId, String certNo, String operator) {
        ChainBlock last = blockRepo.findFirstByOrderByBlockIndexDesc().orElse(null);
        long index = last == null ? 0 : last.getBlockIndex() + 1;
        String prevHash = last == null ? CryptoUtil.GENESIS_PREV : last.getHash();
        long ts = System.currentTimeMillis();
        String hash = CryptoUtil.blockHash(index, prevHash, ts, dataJson);

        List<Map<String, Object>> votes = vote(index, prevHash, ts, dataJson, hash);
        long pass = votes.stream().filter(v -> Boolean.TRUE.equals(v.get("valid"))).count();
        if (pass < 2) {
            throw new ApiException(500, "三节点共识未达成（" + pass + "/3），存证写入失败");
        }

        ChainBlock b = new ChainBlock();
        b.setBlockIndex(index);
        b.setPrevHash(prevHash);
        b.setTimestamp(ts);
        b.setData(dataJson);
        b.setHash(hash);
        b.setCertId(certId);
        b.setCertNo(certNo);
        b.setOperator(operator);
        b.setCreatedAt(LocalDateTime.now());
        try {
            b.setConsensus(om.writeValueAsString(votes));
        } catch (Exception ignored) {
            b.setConsensus("[]");
        }
        return blockRepo.save(b);
    }

    /** 模拟三节点投票（至少 2 票通过才可写入） */
    private List<Map<String, Object>> vote(long index, String prevHash, long ts, String data, String expectedHash) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            long cost = ThreadLocalRandom.current().nextInt(8, 46);
            String nodeHash = CryptoUtil.blockHash(index, prevHash, ts, data);
            boolean ok = nodeHash.equals(expectedHash);
            // 第三个节点模拟偶发的校验失败，用于演示 2/3 容错
            if (i == 2 && ThreadLocalRandom.current().nextInt(100) < 45) {
                ok = false;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("node", NODES[i]);
            m.put("valid", ok);
            m.put("hash", ok ? nodeHash : nodeHash.substring(0, 40) + "…");
            m.put("costMs", cost);
            m.put("message", ok ? "哈希校验通过，投票确认" : "节点响应超时，投票弃权");
            m.put("votedAt", LocalDateTime.now().format(TS_FMT));
            list.add(m);
        }
        return list;
    }

    /** 三节点共识演练（不写入链，仅演示） */
    public Map<String, Object> simulateConsensus(Map<String, Object> payload) {
        ChainBlock last = blockRepo.findFirstByOrderByBlockIndexDesc().orElse(null);
        long index = last == null ? 0 : last.getBlockIndex() + 1;
        String prevHash = last == null ? CryptoUtil.GENESIS_PREV : last.getHash();
        long ts = System.currentTimeMillis();
        String data;
        try {
            data = om.writeValueAsString(payload);
        } catch (Exception e) {
            data = String.valueOf(payload);
        }
        String hash = CryptoUtil.blockHash(index, prevHash, ts, data);
        List<Map<String, Object>> votes = vote(index, prevHash, ts, data, hash);
        long pass = votes.stream().filter(v -> Boolean.TRUE.equals(v.get("valid"))).count();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("index", index);
        res.put("prevHash", prevHash);
        res.put("timestamp", ts);
        res.put("timestampText", new java.util.Date(ts).toInstant()
                .atZone(java.time.ZoneId.systemDefault()).format(TS_FMT));
        res.put("data", data);
        res.put("hash", hash);
        res.put("input", hashInput(index, prevHash, ts, data));
        res.put("nodes", votes);
        res.put("passCount", pass);
        res.put("total", 3);
        res.put("agreed", pass >= 2);
        res.put("written", false);
        res.put("message", pass >= 2 ? "共识达成（" + pass + "/3），本次演练未写入链" : "共识未达成，存证被拒绝");
        return res;
    }

    public static String hashInput(long index, String prevHash, long ts, String data) {
        return index + prevHash + ts + data;
    }

    /** 校验整条链 */
    public Map<String, Object> integrity() {
        List<ChainBlock> list = all();
        Map<String, Object> res = new LinkedHashMap<>();
        long broken = -1;
        String reason = null;
        String prev = null;
        List<Map<String, Object>> detail = new ArrayList<>();
        for (ChainBlock b : list) {
            String expect = CryptoUtil.blockHash(b.getBlockIndex(), b.getPrevHash(), b.getTimestamp(), b.getData());
            boolean hashOk = expect.equals(b.getHash());
            boolean linkOk = prev == null ? CryptoUtil.GENESIS_PREV.equals(b.getPrevHash()) : prev.equals(b.getPrevHash());
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("index", b.getBlockIndex());
            d.put("storedHash", b.getHash());
            d.put("calcHash", expect);
            d.put("hashOk", hashOk);
            d.put("linkOk", linkOk);
            d.put("tampered", b.getOriginalData() != null);
            detail.add(d);
            if (broken < 0) {
                if (!hashOk) {
                    broken = b.getBlockIndex();
                    reason = "第 " + b.getBlockIndex() + " 条记录的数据与哈希不匹配（疑似被篡改）";
                } else if (!linkOk) {
                    broken = b.getBlockIndex();
                    reason = "第 " + b.getBlockIndex() + " 条记录的 prevHash 与前一条 hash 不一致（链式断裂）";
                }
            }
            prev = b.getHash();
        }
        boolean ok = broken < 0;
        res.put("valid", ok);
        res.put("height", list.size());
        res.put("brokenIndex", ok ? null : broken);
        res.put("message", ok ? "链完整" : reason);
        res.put("checkedAt", LocalDateTime.now().format(TS_FMT));
        res.put("detail", detail);
        return res;
    }

    /** 供校验结果页使用的精简完整性结果 */
    public Map<String, Object> integritySimple() {
        Map<String, Object> full = integrity();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("valid", full.get("valid"));
        m.put("brokenIndex", full.get("brokenIndex"));
        m.put("height", full.get("height"));
        m.put("message", full.get("message"));
        return m;
    }

    /** 模拟篡改：修改数据但保留原哈希 */
    @Transactional
    public Map<String, Object> tamper(long index) {
        ChainBlock b = blockRepo.findByBlockIndex(index)
                .orElseThrow(() -> ApiException.notFound("第 " + index + " 条记录不存在"));
        if (b.getOriginalData() == null) {
            b.setOriginalData(b.getData());
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = om.readValue(b.getData(), Map.class);
            map.put("studentName", "被篡改者");
            map.put("degree", map.getOrDefault("degree", "") + "（伪造）");
            map.put("tampered", true);
            b.setData(om.writerWithDefaultPrettyPrinter().writeValueAsString(map));
        } catch (Exception e) {
            b.setData(b.getData() + " [TAMPERED]");
        }
        blockRepo.save(b);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("ok", true);
        res.put("index", index);
        res.put("message", "已模拟篡改第 " + index + " 条记录的数据（哈希未同步更改）");
        return res;
    }

    /** 恢复被篡改的区块 */
    @Transactional
    public Map<String, Object> restore(long index) {
        ChainBlock b = blockRepo.findByBlockIndex(index)
                .orElseThrow(() -> ApiException.notFound("第 " + index + " 条记录不存在"));
        if (b.getOriginalData() != null) {
            b.setData(b.getOriginalData());
            b.setOriginalData(null);
            blockRepo.save(b);
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("ok", true);
        res.put("index", index);
        res.put("message", "第 " + index + " 条记录已恢复为原始数据");
        return res;
    }

    @Transactional
    public Map<String, Object> restoreAll() {
        List<ChainBlock> list = all();
        int n = 0;
        for (ChainBlock b : list) {
            if (b.getOriginalData() != null) {
                b.setData(b.getOriginalData());
                b.setOriginalData(null);
                blockRepo.save(b);
                n++;
            }
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("ok", true);
        res.put("restored", n);
        res.put("message", n == 0 ? "当前没有被篡改的记录" : "已恢复 " + n + " 条记录");
        return res;
    }

    /** 生成创世区块（仅初始化时使用） */
    @Transactional
    public ChainBlock genesis() {
        ChainBlock last = blockRepo.findFirstByOrderByBlockIndexDesc().orElse(null);
        if (last != null) {
            return last;
        }
        String data = "{\"event\":\"GENESIS\",\"remark\":\"毕业证存证链创世区块 · 石家庄信息工程职业学院\"}";
        long ts = System.currentTimeMillis();
        ChainBlock b = new ChainBlock();
        b.setBlockIndex(0L);
        b.setPrevHash(CryptoUtil.GENESIS_PREV);
        b.setTimestamp(ts);
        b.setData(data);
        b.setHash(CryptoUtil.blockHash(0, CryptoUtil.GENESIS_PREV, ts, data));
        b.setOperator("SYSTEM");
        b.setConsensus("[]");
        return blockRepo.save(b);
    }
}
