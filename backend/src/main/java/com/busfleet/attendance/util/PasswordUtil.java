package com.busfleet.attendance.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 密码加密工具类
 */
@Component
public class PasswordUtil {

    private static final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    /**
     * 密码强度要求：至少6位，包含字母和数字
     */
    private static final String PASSWORD_PATTERN = "^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d@$!%*#?&]{6,}$";

    /**
     * 加密密码
     */
    public String encode(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    /**
     * 验证密码
     */
    public boolean matches(String rawPassword, String encodedPassword) {
        // 兼容旧的明文密码（用于迁移期间）
        if (encodedPassword != null && !encodedPassword.startsWith("$2a$")) {
            return rawPassword.equals(encodedPassword);
        }
        return encoder.matches(rawPassword, encodedPassword);
    }

    /**
     * 检查密码强度
     * @return true 如果密码符合要求
     */
    public boolean isValidPassword(String password) {
        if (password == null || password.length() < 6) {
            return false;
        }
        return password.matches(PASSWORD_PATTERN);
    }

    /**
     * 获取密码强度提示
     */
    public String getPasswordRequirement() {
        return "密码至少6位，必须包含字母和数字";
    }
}
