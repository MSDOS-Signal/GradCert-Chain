package com.gradcert.web;

import com.gradcert.common.ApiException;
import com.gradcert.model.User;
import com.gradcert.repo.UserRepository;
import com.gradcert.security.Ctx;
import com.gradcert.security.RequireRole;
import com.gradcert.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequireRole("SUPER_ADMIN")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepo;
    private final BCryptPasswordEncoder encoder;
    private final AuditService audit;

    @GetMapping
    public List<Map<String, Object>> list() {
        return userRepo.findAllByOrderByIdAsc().stream().map(AuthController::userMap).toList();
    }

    @PostMapping
    public Map<String, Object> create(@RequestBody Map<String, String> body) {
        String username = body.getOrDefault("username", "").trim();
        String password = body.getOrDefault("password", "123456");
        String role = body.getOrDefault("role", "GRADUATE");
        if (username.isEmpty()) {
            throw ApiException.badRequest("用户名不能为空");
        }
        if (userRepo.existsByUsername(username)) {
            throw ApiException.badRequest("用户名已存在");
        }
        User u = new User();
        u.setUsername(username);
        u.setPassword(encoder.encode(password));
        u.setRealName(body.getOrDefault("realName", username));
        u.setRole(role);
        u.setStudentNo(body.get("studentNo"));
        u.setCollege(body.get("college"));
        u.setPhone(body.get("phone"));
        u.setCreatedAt(LocalDateTime.now());
        userRepo.save(u);
        audit.log("新增用户", username, "角色：" + AuthController.roleText(role));
        return Map.of("message", "用户 " + username + " 创建成功，初始密码 " + password);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        Ctx.Principal p = Ctx.get();
        User u = userRepo.findById(id).orElseThrow(() -> ApiException.notFound("用户不存在"));
        if (u.getId().equals(p.getId())) {
            throw ApiException.badRequest("不能删除当前登录账号");
        }
        if (userRepo.countByRole("SUPER_ADMIN") <= 1 && "SUPER_ADMIN".equals(u.getRole())) {
            throw ApiException.badRequest("系统至少需要保留一个超级管理员");
        }
        userRepo.delete(u);
        audit.log("删除用户", u.getUsername(), "删除角色：" + AuthController.roleText(u.getRole()));
        return Map.of("message", "用户已删除");
    }

    @PostMapping("/{id}/role")
    public Map<String, Object> assignRole(@PathVariable Long id, @RequestBody Map<String, String> body) {
        User u = userRepo.findById(id).orElseThrow(() -> ApiException.notFound("用户不存在"));
        String role = body.getOrDefault("role", "");
        if (!List.of("GRADUATE", "ACADEMIC", "EMPLOYER", "SUPER_ADMIN").contains(role)) {
            throw ApiException.badRequest("非法角色");
        }
        String old = u.getRole();
        u.setRole(role);
        userRepo.save(u);
        audit.log("分配角色", u.getUsername(),
                AuthController.roleText(old) + " → " + AuthController.roleText(role));
        return Map.of("message", "角色已更新为 " + AuthController.roleText(role));
    }

    @PostMapping("/{id}/freeze")
    public Map<String, Object> freeze(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Ctx.Principal p = Ctx.get();
        User u = userRepo.findById(id).orElseThrow(() -> ApiException.notFound("用户不存在"));
        if (u.getId().equals(p.getId())) {
            throw ApiException.badRequest("不能冻结当前登录账号");
        }
        boolean frozen = Boolean.parseBoolean(String.valueOf(body.getOrDefault("frozen", true)));
        u.setFrozen(frozen);
        userRepo.save(u);
        audit.log(frozen ? "冻结用户" : "解冻用户", u.getUsername(), "账号状态变更");
        return Map.of("message", frozen ? "账号已冻结" : "账号已解冻");
    }

    @PostMapping("/{id}/reset")
    public Map<String, Object> reset(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        User u = userRepo.findById(id).orElseThrow(() -> ApiException.notFound("用户不存在"));
        String pwd = body == null ? "123456" : body.getOrDefault("password", "123456");
        u.setPassword(encoder.encode(pwd));
        userRepo.save(u);
        audit.log("重置密码", u.getUsername(), "管理员重置用户密码");
        return Map.of("message", "密码已重置为 " + pwd);
    }
}
