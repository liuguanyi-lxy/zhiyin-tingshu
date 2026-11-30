package com.atguigu.tingshu.order.helper;

import com.atguigu.tingshu.common.execption.GuiguException;
import com.atguigu.tingshu.common.result.ResultCodeEnum;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignHelperTest {

    @org.junit.jupiter.api.BeforeAll
    static void setUpSignKey() {
        //【修复#3】密钥改为配置注入后，测试显式设定固定密钥保证可重复
        SignHelper.setSignKey("test-only-signing-key-for-unit-tests-32-chars");
    }

    @Test
    void acceptsUntamperedOrderData() {
        Map<String, Object> parameters = parameters(System.currentTimeMillis(), "19.90");
        String sign = SignHelper.getSign(new HashMap<>(parameters));
        assertTrue(sign.matches("[0-9a-f]{64}"));
        assertFalse(sign.matches("[0-9a-f]{32}"));
        parameters.put("sign", sign);

        assertDoesNotThrow(() -> SignHelper.checkSign(parameters));
    }

    @Test
    void rejectsMalformedSignature() {
        Map<String, Object> parameters = parameters(System.currentTimeMillis(), "19.90");
        parameters.put("sign", "not-a-valid-signature");

        GuiguException exception = assertThrows(GuiguException.class,
                () -> SignHelper.checkSign(parameters));

        assertEquals(ResultCodeEnum.SIGN_ERROR.getCode(), exception.getCode());
    }

    @Test
    void signatureIsOrderIndependentAndCoversParameterNames() {
        Map<String, Object> first = parameters(System.currentTimeMillis(), "19.90");
        Map<String, Object> sameDataDifferentInsertionOrder = new java.util.LinkedHashMap<>();
        sameDataDifferentInsertionOrder.put("tradeNo", "trade-001");
        sameDataDifferentInsertionOrder.put("orderAmount", "19.90");
        sameDataDifferentInsertionOrder.put("timestamp", first.get("timestamp"));
        Map<String, Object> differentParameterName = new java.util.LinkedHashMap<>();
        differentParameterName.put("tradeNo", "trade-001");
        differentParameterName.put("amount", "19.90");
        differentParameterName.put("timestamp", first.get("timestamp"));

        assertEquals(SignHelper.getSign(first), SignHelper.getSign(sameDataDifferentInsertionOrder));
        assertNotEquals(SignHelper.getSign(first), SignHelper.getSign(differentParameterName));
    }

    @Test
    void rejectsOrderAmountTampering() {
        Map<String, Object> parameters = parameters(System.currentTimeMillis(), "19.90");
        parameters.put("sign", SignHelper.getSign(new HashMap<>(parameters)));
        parameters.put("orderAmount", "0.01");

        GuiguException exception = assertThrows(GuiguException.class,
                () -> SignHelper.checkSign(parameters));

        assertEquals(ResultCodeEnum.SIGN_ERROR.getCode(), exception.getCode());
    }

    @Test
    void rejectsExpiredSignature() {
        Map<String, Object> parameters = parameters(System.currentTimeMillis() - 500_001, "19.90");
        parameters.put("sign", SignHelper.getSign(new HashMap<>(parameters)));

        GuiguException exception = assertThrows(GuiguException.class,
                () -> SignHelper.checkSign(parameters));

        assertEquals(ResultCodeEnum.SIGN_OVERDUE.getCode(), exception.getCode());
    }

    private Map<String, Object> parameters(long timestamp, String orderAmount) {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("timestamp", timestamp);
        parameters.put("orderAmount", orderAmount);
        parameters.put("tradeNo", "trade-001");
        return parameters;
    }
}
