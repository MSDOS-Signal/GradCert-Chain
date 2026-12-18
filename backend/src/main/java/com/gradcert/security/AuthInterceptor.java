package com.gradcert.security;

import com.gradcert.common.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse resp, Object handler) {
        if (!(handler instanceof HandlerMethod hm)) {
            return true;
        }
        // 先尝试解析令牌，便于公开接口记录操作人
        String auth = req.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            try {
                Ctx.set(jwtUtil.parse(auth.substring(7)));
            } catch (Exception ignored) {
                Ctx.clear();
            }
        }

        boolean isPublic = hm.getMethodAnnotation(PublicApi.class) != null
                || hm.getBeanType().getAnnotation(PublicApi.class) != null;
        if (isPublic) {
            return true;
        }

        if (Ctx.get() == null) {
            throw ApiException.unauthorized("登录状态已失效，请重新登录");
        }

        RequireRole rr = hm.getMethodAnnotation(RequireRole.class);
        if (rr == null) {
            rr = hm.getBeanType().getAnnotation(RequireRole.class);
        }
        if (rr != null && rr.value().length > 0) {
            String role = Ctx.get().getRole();
            boolean ok = false;
            for (String r : rr.value()) {
                if (r.equals(role)) {
                    ok = true;
                    break;
                }
            }
            if (!ok) {
                throw ApiException.forbidden("越权访问：当前角色【" + roleName(role) + "】无权调用该接口");
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse resp, Object handler, Exception ex) {
        Ctx.clear();
    }

    public static String roleName(String role) {
        return switch (role == null ? "" : role) {
            case "GRADUATE" -> "毕业生";
            case "ACADEMIC" -> "教务处管理员";
            case "EMPLOYER" -> "用人单位";
            case "SUPER_ADMIN" -> "超级管理员";
            default -> role;
        };
    }
}
