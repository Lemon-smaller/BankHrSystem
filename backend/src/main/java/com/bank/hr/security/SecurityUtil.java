package com.bank.hr.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class SecurityUtil {
    private SecurityUtil() {
    }

    public static JwtUserPrincipal currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof JwtUserPrincipal)) {
            return null;
        }
        return (JwtUserPrincipal) authentication.getPrincipal();
    }

    public static String currentEmployeeId() {
        JwtUserPrincipal principal = currentUser();
        return principal == null ? null : principal.getEmployeeId();
    }
}
