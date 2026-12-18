package com.gradcert.web;

import com.gradcert.model.Message;
import com.gradcert.repo.MessageRepository;
import com.gradcert.security.Ctx;
import com.gradcert.security.RequireRole;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
@RequireRole
@RequiredArgsConstructor
public class MessageController {

    private final MessageRepository msgRepo;

    @GetMapping
    public List<Map<String, Object>> list() {
        Long uid = Ctx.get().getId();
        return msgRepo.findByUserIdOrderByIdDesc(uid).stream().map(m -> {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", m.getId());
            r.put("title", m.getTitle());
            r.put("content", m.getContent());
            r.put("type", m.getType());
            r.put("isRead", m.isRead());
            r.put("certId", m.getCertId());
            r.put("createdAt", m.getCreatedAt() == null ? null
                    : m.getCreatedAt().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
            return r;
        }).toList();
    }

    @GetMapping("/unread")
    public Map<String, Object> unread() {
        Long uid = Ctx.get().getId();
        return Map.of("count", msgRepo.countByUserIdAndIsReadFalse(uid));
    }

    @PostMapping("/{id}/read")
    public Map<String, Object> read(@PathVariable Long id) {
        Message m = msgRepo.findById(id).orElseThrow();
        m.setRead(true);
        msgRepo.save(m);
        return Map.of("message", "ok");
    }

    @PostMapping("/read-all")
    public Map<String, Object> readAll() {
        Long uid = Ctx.get().getId();
        List<Message> list = msgRepo.findByUserIdAndIsReadFalse(uid);
        list.forEach(m -> m.setRead(true));
        msgRepo.saveAll(list);
        return Map.of("message", "已全部标记为已读", "count", list.size());
    }
}
