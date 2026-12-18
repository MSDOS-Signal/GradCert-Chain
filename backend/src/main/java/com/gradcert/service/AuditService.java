package com.gradcert.service;

import com.gradcert.model.AuditLog;
import com.gradcert.repo.AuditLogRepository;
import com.gradcert.security.Ctx;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository repo;

    public void log(String action, String target, String detail) {
        AuditLog a = new AuditLog();
        Ctx.Principal p = Ctx.get();
        a.setUsername(p == null ? "匿名访客" : p.getUsername());
        a.setRole(p == null ? "GUEST" : p.getRole());
        a.setAction(action);
        a.setTarget(target);
        a.setDetail(detail);
        a.setIp(currentIp());
        repo.save(a);
    }

    public static String currentIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) return "-";
            HttpServletRequest req = attrs.getRequest();
            String ip = req.getHeader("X-Forwarded-For");
            if (ip == null || ip.isBlank()) ip = req.getRemoteAddr();
            return ip;
        } catch (Exception e) {
            return "-";
        }
    }

    public void write(String username, String role, String action, String target, String detail, String ip) {
        AuditLog a = new AuditLog();
        a.setUsername(username);
        a.setRole(role);
        a.setAction(action);
        a.setTarget(target);
        a.setDetail(detail);
        a.setIp(ip == null ? "-" : ip);
        repo.save(a);
    }
}
