package com.gradcert.web;

import com.gradcert.common.ApiException;
import com.gradcert.model.User;
import com.gradcert.repo.UserRepository;
import com.gradcert.security.Ctx;
import com.gradcert.security.JwtUtil;
import com.gradcert.security.PublicApi;
import com.gradcert.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepo;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder;
    private final AuditService audit;

    @PublicApi
    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        String username = body.getOrDefault("username", "").trim();
        String password = body.getOrDefault("password", "");
        if (username.isEmpty() || password.isEmpty()) {
            throw ApiException.badRequest("请输入用户名和密码");
        }
        User u = userRepo.findByUsername(username)
                .orElseThrow(() -> ApiException.unauthorized("用户名或密码错误"));
        if (!encoder.matches(password, u.getPassword())) {
            throw ApiException.unauthorized("用户名或密码错误");
        }
        if (u.isFrozen()) {
            throw ApiException.forbidden("该账号已被冻结，请联系超级管理员");
        }
        u.setLastLoginAt(LocalDateTime.now());
        userRepo.save(u);
        String token = jwtUtil.create(u.getId(), u.getUsername(), u.getRealName(), u.getRole());
        audit.write(u.getUsername(), u.getRole(), "登录系统", "账号 " + u.getUsername(), "登录成功", null);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("token", token);
        res.put("user", userMap(u));
        return res;
    }

    @GetMapping("/me")
    public Map<String, Object> me() {
        Ctx.Principal p = Ctx.get();
        User u = userRepo.findById(p.getId()).orElseThrow(() -> ApiException.unauthorized("账号不存在"));
        return userMap(u);
    }

    @PostMapping("/password")
    public Map<String, Object> changePassword(@RequestBody Map<String, String> body) {
        Ctx.Principal p = Ctx.get();
        User u = userRepo.findById(p.getId()).orElseThrow(() -> ApiException.unauthorized("账号不存在"));
        String oldPwd = body.getOrDefault("oldPassword", "");
        String newPwd = body.getOrDefault("newPassword", "");
        if (!encoder.matches(oldPwd, u.getPassword())) {
            throw ApiException.badRequest("原密码不正确");
        }
        if (newPwd.length() < 6) {
            throw ApiException.badRequest("新密码长度不能少于 6 位");
        }
        u.setPassword(encoder.encode(newPwd));
        userRepo.save(u);
        audit.log("修改密码", u.getUsername(), "用户自助修改登录密码");
        return Map.of("message", "密码修改成功，请重新登录");
    }

    @PostMapping("/logout")
    public Map<String, Object> logout() {
        audit.log("退出登录", "-", "用户主动退出");
        return Map.of("message", "已退出登录");
    }

    public static Map<String, Object> userMap(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("realName", u.getRealName());
        m.put("role", u.getRole());
        m.put("roleText", roleText(u.getRole()));
        m.put("studentNo", u.getStudentNo());
        m.put("college", u.getCollege());
        m.put("phone", u.getPhone());
        m.put("frozen", u.isFrozen());
        m.put("lastLoginAt", u.getLastLoginAt() == null ? null
                : u.getLastLoginAt().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return m;
    }

    public static String roleText(String role) {
        return switch (role == null ? "" : role) {
            case "GRADUATE" -> "毕业生";
            case "ACADEMIC" -> "教务处管理员";
            case "EMPLOYER" -> "用人单位";
            case "SUPER_ADMIN" -> "超级管理员";
            default -> role;
        };
    }
}
