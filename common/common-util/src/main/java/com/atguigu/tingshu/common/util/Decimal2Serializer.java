package com.atguigu.tingshu.common.util;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

import java.io.IOException;
import java.math.BigDecimal;

/**
 * 将数值按 HALF_UP 规则保留两位小数，并以 JSON 字符串形式输出的 Jackson 序列化器。
 */
public class Decimal2Serializer extends JsonSerializer<Object> {

    /**
     * 将待序列化的非空值转换为 BigDecimal，保留两位小数后写入 JSON 字符串。
     * 例如，数值 12.345 会被序列化为字符串 "12.35"。
     *
     * @param value 待序列化的值
     * @param jsonGenerator 用于写出 JSON 内容的生成器
     * @param serializerProvider Jackson 序列化上下文
     * @throws IOException 写出 JSON 内容时发生 I/O 错误
     * @throws JsonProcessingException 生成 JSON 内容时发生错误
     */
    @Override
    public void serialize(Object value, JsonGenerator jsonGenerator, SerializerProvider serializerProvider) throws IOException, JsonProcessingException {
        if (value != null) {
            BigDecimal bigDecimal = new BigDecimal(value.toString()).setScale(2,BigDecimal.ROUND_HALF_UP);
            jsonGenerator.writeString(bigDecimal.toString());
        }
    }
}