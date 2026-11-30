package com.atguigu.tingshu.common.util;


import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * Exception工具类
 */
public class ExceptionUtil {

    /**
     * 获取异常堆栈信息
     * @param e  异常
     * @return    返回异常堆栈字符串
     */
    public static String getErrorMessage(Exception e) {
        // StringWriter / PrintWriter 都是内存流，close() 是空实现，不会占用系统资源，
        // 因此无需 try-finally 关闭，也不会抛异常
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        e.printStackTrace(pw);
        pw.flush();
        return sw.toString();
    }
}
