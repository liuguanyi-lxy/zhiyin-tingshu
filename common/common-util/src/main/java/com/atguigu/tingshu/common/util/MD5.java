package com.atguigu.tingshu.common.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;


/**
 * 提供 MD5 摘要计算的工具类。
 *
 * <p>MD5 是单向摘要算法，不是可逆加密。由于 MD5 已不具备抵抗碰撞攻击的安全性，
 * 不应用于新密码存储或数字签名；本工具仅保留供旧数据格式兼容使用。</p>
 */
public final class MD5 {

    /**
     * 计算字符串的 MD5 摘要，并以小写十六进制字符串返回。
     *
     * <p>输入字符串会先使用平台默认字符集转换为字节，因此不同平台或字符集配置下，
     * 同一非 ASCII 字符串可能得到不同摘要。需要跨平台保持一致时，应明确指定字符集。</p>
     *
     * @param strSrc 非 null 的待计算摘要字符串
     * @return 由 32 个小写十六进制字符组成的 MD5 摘要
     * @throws NullPointerException {@code strSrc} 为 null 时抛出
     * @throws RuntimeException 获取 MD5 摘要算法失败时抛出
     */
    public static String encrypt(String strSrc) {
        try {
            // 每个字节会拆成两个 4 位数值（高位和低位），用该表映射为小写十六进制字符。
            char hexChars[] = { '0', '1', '2', '3', '4', '5', '6', '7', '8',
                    '9', 'a', 'b', 'c', 'd', 'e', 'f' };
            // 按当前 JVM 的默认字符集编码；若需固定摘要结果，应在此明确指定字符集。
            byte[] bytes = strSrc.getBytes();
            // 获取 MD5 摘要计算器，并将输入字节作为待计算的数据。
            MessageDigest md = MessageDigest.getInstance("MD5");
            md.update(bytes);
            // 计算摘要；MD5 结果固定为 16 个字节。
            bytes = md.digest();
            // 一个字节对应两个十六进制字符，因此结果字符数组长度是字节数的两倍。
            int j = bytes.length;
            char[] chars = new char[j * 2];
            int k = 0;
            for (int i = 0; i < bytes.length; i++) {
                byte b = bytes[i];
                // 取高 4 位并映射到十六进制字符；无符号右移后屏蔽其他位。
                chars[k++] = hexChars[b >>> 4 & 0xf];
                // 取低 4 位并映射到十六进制字符。
                chars[k++] = hexChars[b & 0xf];
            }
            // 将转换后的字符拼成最终的小写十六进制摘要字符串。
            return new String(chars);
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            throw new RuntimeException("MD5加密出错！！+" + e);
        }
    }

}
