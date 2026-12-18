package com.gradcert.security;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 当前登录用户上下文 */
public class Ctx {
    @Data
    @AllArgsConstructor
    public static class Principal {
        private Long id;
        private String username;
        private String realName;
        private String role;
    }

    private static final ThreadLocal<Principal> HOLDER = new ThreadLocal<>();

    public static void set(Principal p) {
        HOLDER.set(p);
    }

    public static Principal get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }

    public static boolean hasRole(String... roles) {
        Principal p = get();
        if (p == null) return false;
        for (String r : roles) {
            if (r.equals(p.getRole())) return true;
        }
        return false;
    }
}
