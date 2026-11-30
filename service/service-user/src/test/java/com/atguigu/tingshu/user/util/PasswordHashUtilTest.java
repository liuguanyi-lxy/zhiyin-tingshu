package com.atguigu.tingshu.user.util;

import com.atguigu.tingshu.common.util.MD5;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHashUtilTest {

    @Test
    void encodesNewPasswordsWithSaltedBcrypt() {
        String firstHash = PasswordHashUtil.encode("correct horse battery staple");
        String secondHash = PasswordHashUtil.encode("correct horse battery staple");

        assertTrue(firstHash.startsWith("$2"));
        assertNotEquals(firstHash, secondHash);
        assertTrue(PasswordHashUtil.matches("correct horse battery staple", firstHash));
        assertFalse(PasswordHashUtil.matches("incorrect password", firstHash));
        assertFalse(PasswordHashUtil.isLegacyMd5Hash(firstHash));
    }

    @Test
    void verifiesLegacyMd5HashesForLoginMigration() {
        String legacyHash = MD5.encrypt("legacy password");

        assertTrue(PasswordHashUtil.isLegacyMd5Hash(legacyHash));
        assertTrue(PasswordHashUtil.matches("legacy password", legacyHash));
        assertFalse(PasswordHashUtil.matches("wrong password", legacyHash));
    }
}
