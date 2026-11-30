package com.atguigu.tingshu.user.util;

import com.atguigu.tingshu.common.util.MD5;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 密码摘要工具。新密码使用 BCrypt；旧 MD5 摘要仅为登录迁移而保留校验能力。
 */
public final class PasswordHashUtil {

    private static final BCryptPasswordEncoder BCRYPT = new BCryptPasswordEncoder();
    private static final Pattern BCRYPT_HASH =
            Pattern.compile("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");
    private static final Pattern LEGACY_MD5_HASH = Pattern.compile("^[0-9a-f]{32}$");

    private PasswordHashUtil() {
    }

    /**
     * 生成带随机盐的 BCrypt 密码摘要。
     */
    public static String encode(String rawPassword) {
        return BCRYPT.encode(Objects.requireNonNull(rawPassword, "rawPassword"));
    }

    /**
     * 校验明文密码，兼容验证历史 MD5 摘要以便用户登录时迁移。
     */
    public static boolean matches(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null) {
            return false;
        }
        if (BCRYPT_HASH.matcher(storedHash).matches()) {
            return BCRYPT.matches(rawPassword, storedHash);
        }
        if (LEGACY_MD5_HASH.matcher(storedHash).matches()) {
            byte[] calculated = MD5.encrypt(rawPassword).getBytes(StandardCharsets.US_ASCII);
            byte[] stored = storedHash.getBytes(StandardCharsets.US_ASCII);
            return MessageDigest.isEqual(calculated, stored);
        }
        return false;
    }

    /**
     * 判断存储值是否为需要在成功登录后升级的旧 MD5 摘要。
     */
    public static boolean isLegacyMd5Hash(String storedHash) {
        return storedHash != null && LEGACY_MD5_HASH.matcher(storedHash).matches();
    }
}
