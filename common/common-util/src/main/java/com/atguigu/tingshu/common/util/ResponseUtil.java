package com.atguigu.tingshu.common.util;

import com.atguigu.tingshu.common.result.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import java.io.IOException;

/**
 * 将统一响应对象写入 Servlet HTTP 响应的工具类。
 *
 * <p>该工具会把 HTTP 状态码设置为 {@code 200 OK}，并将 {@link Result} 序列化为 JSON
 * 写入响应输出流。业务成功或失败状态应由 {@code Result} 对象中的字段表达；本类不会
 * 根据业务结果修改 HTTP 状态码。</p>
 */
public class ResponseUtil {

    /**
     * 将统一响应对象作为 JSON 写入 HTTP 响应。
     *
     * <p>每次调用都会创建一个默认配置的 Jackson {@link ObjectMapper}，设置响应状态码为
     * {@code 200 OK}、内容类型为 JSON UTF-8，然后使用响应的字符输出流写入序列化结果。
     * 写入期间发生 {@link IOException} 时会打印异常堆栈并吞掉异常，调用方不会收到该异常。</p>
     *
     * @param response 当前请求对应的 Servlet 响应；不能为 {@code null}
     * @param r        要序列化为 JSON 的统一响应对象；不能为 {@code null}
     */
    public static void out(HttpServletResponse response, Result r) {
        // 使用默认配置创建序列化器；这里没有复用 Spring 管理的 ObjectMapper 配置。
        ObjectMapper mapper = new ObjectMapper();
        // HTTP 层始终返回 200；业务层的成功/失败信息由 Result 自身承载。
        response.setStatus(HttpStatus.OK.value());
        // 告知客户端响应体为 JSON，并指定 UTF-8 编码。
        response.setContentType(MediaType.APPLICATION_JSON_UTF8_VALUE);
        try {
            // 将 Result 对象序列化为 JSON 并写入响应的字符输出流。
            mapper.writeValue(response.getWriter(), r);
        } catch (IOException e) {
            // 当前实现只打印异常，不向调用方传播，也不尝试再次写入错误响应。
            e.printStackTrace();
        }
    }
}
