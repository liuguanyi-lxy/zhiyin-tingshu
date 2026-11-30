package com.atguigu.tingshu.order.helper;

import com.atguigu.tingshu.common.execption.GuiguException;
import com.atguigu.tingshu.common.result.ResultCodeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Date;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

@Schema(description="使用 HMAC-SHA-256 对订单数据签名并验签")
public class SignHelper {

    /**
     * 签名密钥。
     * 启动时由 OrderSignKeyConfig 从配置中心注入。未配置时保持空值并拒绝签名，
     * 避免使用任何仓库内可预测的默认密钥。
     */
    public static final int MIN_SIGN_KEY_LENGTH = 32;
    private static volatile String signKey = "";

    /** 供配置类注入真实密钥；测试中也可显式设置 */
    public static void setSignKey(String key) {
        if (!StringUtils.hasText(key) || key.length() < MIN_SIGN_KEY_LENGTH) {
            throw new IllegalArgumentException("Order signing key must contain at least 32 characters");
        }
        signKey = key;
    }

    static String currentSignKey() {
        return signKey;
    }
    /**
     * 验签方法
     * @param parameterMap
     */
    public static void checkSign(Map<String, Object> parameterMap){
        //校验签名时间
        //获取订单信息的时间戳
        Long remoteTimestamp = (Long)parameterMap.get("timestamp");
        if(StringUtils.isEmpty(remoteTimestamp)){
            throw new GuiguException(ResultCodeEnum.SIGN_ERROR);
        }
        long currentTimestamp = getTimestamp();
        if (Math.abs(currentTimestamp - remoteTimestamp) > 500000) {
            throw new GuiguException(ResultCodeEnum.SIGN_OVERDUE);
        }

        Object remoteSignValue = parameterMap.get("sign");
        if (!(remoteSignValue instanceof String signRemote)
                || !signRemote.matches("[0-9a-f]{64}")) {
            throw new GuiguException(ResultCodeEnum.SIGN_ERROR);
        }
        String signLocal = getSign(parameterMap);
        if (!MessageDigest.isEqual(
                signRemote.getBytes(StandardCharsets.US_ASCII),
                signLocal.getBytes(StandardCharsets.US_ASCII))) {
            throw new GuiguException(ResultCodeEnum.SIGN_ERROR);
        }
    }

    /**
     * 请求数据获取签名
     * @param parameterMap
     * @return
     */
    public static String getSign(Map<String, Object> parameterMap) {
        if (!StringUtils.hasText(signKey) || signKey.length() < MIN_SIGN_KEY_LENGTH) {
            throw new IllegalStateException("Order signing key is not configured");
        }
        // 签名本身不参与计算。
        if(parameterMap.containsKey("sign")) {
            parameterMap.remove("sign");
        }

        // 对键排序并使用长度前缀编码，避免字段顺序或分隔符歧义。
        TreeMap<String, Object> sorted = new TreeMap<>(parameterMap);
        StringBuilder canonical = new StringBuilder();
        for (Map.Entry<String, Object> param : sorted.entrySet()) {
            appendLengthPrefixed(canonical, param.getKey());
            Object value = param.getValue();
            if (value == null) {
                canonical.append("-1:");
            } else {
                appendLengthPrefixed(canonical, String.valueOf(value));
            }
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(canonical.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Unable to generate order signature", e);
        }
    }

    private static void appendLengthPrefixed(StringBuilder target, String value) {
        target.append(value.length()).append(':').append(value);
    }

    /**
     * 获取时间戳
     * @return
     */
    public static long getTimestamp() {
        return new Date().getTime();
    }

}
