package com.atguigu.tingshu.common.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * 获取客户端 IP 地址的工具类。
 *
 * <p>在请求经过 Nginx 等反向代理时，直接读取 {@code request.getRemoteAddr()}
 * 通常只能得到代理服务器的地址，因此需要依次读取代理可能放入请求头中的
 * 客户端地址。每个请求头都可能被伪造，生产环境应只信任来自受控代理的请求，
 * 并在代理层覆盖或删除不受信任的相关请求头。</p>
 */
public class IpUtil {

    /**
     * 获取 Servlet 环境下的客户端 IP 地址。
     *
     * <p>依次从常见代理请求头中读取地址：
     * {@code x-forwarded-for}、{@code Proxy-Client-IP}、
     * {@code WL-Proxy-Client-IP}。如果以上请求头都没有有效值，
     * 最后使用 {@code getRemoteAddr()} 获取与服务器直接建立连接的地址。</p>
     *
     * <p>本地访问时，{@code getRemoteAddr()} 一般为 {@code 127.0.0.1}；
     * 此时会再读取本机网卡的 IP 地址，方便日志中记录服务器自身 IP。</p>
     *
     * @param request 当前 HTTP Servlet 请求
     * @return 客户端 IP 地址；读取过程中发生异常时返回空字符串
     */
    public static String getIpAddress(HttpServletRequest request) {
        String ipAddress = null;
        try {
            // 获取标准代理请求头。经过多层代理时，该值可能是逗号分隔的地址列表。
            ipAddress = request.getHeader("x-forwarded-for");
            if (ipAddress == null || ipAddress.length() == 0 || "unknown".equalsIgnoreCase(ipAddress)) {
                // Apache 代理常用的客户端地址请求头。
                ipAddress = request.getHeader("Proxy-Client-IP");
            }
            if (ipAddress == null || ipAddress.length() == 0 || "unknown".equalsIgnoreCase(ipAddress)) {
                // WebLogic 代理常用的客户端地址请求头。
                ipAddress = request.getHeader("WL-Proxy-Client-IP");
            }
            if (ipAddress == null || ipAddress.length() == 0 || "unknown".equalsIgnoreCase(ipAddress)) {
                // 前面的代理请求头都不可用时，读取当前 TCP 连接的远程地址。
                ipAddress = request.getRemoteAddr();
                if (ipAddress.equals("127.0.0.1")) {
                    // 本地直接访问时，将回环地址替换为本机网卡的实际 IP。
                    InetAddress inet = null;
                    try {
                        inet = InetAddress.getLocalHost();
                    } catch (UnknownHostException e) {
                        // 打印异常便于定位本机地址解析失败的原因。
                        e.printStackTrace();
                    }
                    ipAddress = inet.getHostAddress();
                }
            }
            // IPv4 地址最多为 15 个字符，例如 255.255.255.255。
            // 多个代理时，x-forwarded-for 的格式通常是：
            // "客户端IP, 代理1IP, 代理2IP"，第一个地址通常是客户端地址。
            if (ipAddress != null && ipAddress.length() > 15) {
                if (ipAddress.indexOf(",") > 0) {
                    ipAddress = ipAddress.substring(0, ipAddress.indexOf(","));
                }
            }
        } catch (Exception e) {
            // 避免 IP 获取失败影响正常业务代码的执行。
            ipAddress="";
        }

        return ipAddress;
    }

    /**
     * 获取 Spring Cloud Gateway 等响应式环境下的客户端 IP 地址。
     *
     * <p>该方法不是通过 {@code HttpServletRequest} 获取地址，而是读取
     * {@code ServerHttpRequest} 的请求头以及远程地址。依次检查多个代理请求头，
     * 找到有效地址后立即使用；如果都不存在，则回退到 TCP 连接的远程地址。</p>
     *
     * @param request 当前响应式 Gateway 请求
     * @return 客户端 IP 地址；获取失败时可能返回空字符串或空地址字符串
     */
    public static String getGatewayIpAddress(ServerHttpRequest request) {
        HttpHeaders headers = request.getHeaders();
        // 优先读取最常见的代理请求头。
        String ip = headers.getFirst("x-forwarded-for");
        if (ip != null && ip.length() != 0 && !"unknown".equalsIgnoreCase(ip)) {
            // 多次反向代理后，请求头可能包含多个 IP：
            // "客户端IP, 代理1IP, 代理2IP"，第一个值通常是原始客户端 IP。
            if (ip.indexOf(",") != -1) {
                ip = ip.split(",")[0];
            }
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            // 尝试读取各代理或负载均衡器使用的兼容请求头。
            ip = headers.getFirst("Proxy-Client-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = headers.getFirst("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            // 部分代理使用 HTTP_CLIENT_IP 请求头传递客户端地址。
            ip = headers.getFirst("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = headers.getFirst("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            // 常见于 Nginx 配置的 X-Real-IP 请求头。
            ip = headers.getFirst("X-Real-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            // 所有代理请求头都不可用时，回退到当前远程连接地址。
            // getRemoteAddress() 为空时会抛出空指针异常，因此在 Gateway 中应确保连接地址存在。
            ip = request.getRemoteAddress().getAddress().getHostAddress();
        }
        return ip;
    }
}