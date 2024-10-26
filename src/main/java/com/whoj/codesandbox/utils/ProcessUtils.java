package com.whoj.codesandbox.utils;

import com.whoj.codesandbox.model.ExecuteMessage;
import org.springframework.util.StopWatch;

import java.io.*;

/**
 * 进程工具类
 */
public class ProcessUtils {

    /**
     * 获取进程执行信息
     * @param process
     * @return
     */

    public static ExecuteMessage getProcessMessage(Process process) {
        ExecuteMessage res = new ExecuteMessage();
        try {
            // 等待程序执行，获取操作码
            int exitValue = process.waitFor();
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(process.getInputStream())); //得到控制台输出流
            StringBuilder compileOutputStringBuilder = new StringBuilder(); // 编译信息
            String compileOutputLine;
            while ((compileOutputLine = bufferedReader.readLine()) != null) {
                compileOutputStringBuilder.append(compileOutputLine);
            }
            res.setMessage(compileOutputStringBuilder.toString());
            if (exitValue != 0)
                res.setErrorMessage(errorMessage(process));
        } catch (Exception e) {
            e.printStackTrace();
        }
        res.setExitValue(process.exitValue());
        return res;
    }

    public static ExecuteMessage runProcessMessage(Process process, String input, Long time) {
        ExecuteMessage res = new ExecuteMessage();
        StopWatch stopWatch = new StopWatch();
        try {
            InputStream inputStream = process.getInputStream();
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream)); //得到控制台输出流
            OutputStreamWriter outputStreamWriter = new OutputStreamWriter(process.getOutputStream());
            stopWatch.start(); // 开始计时

            outputStreamWriter.write(input);
            outputStreamWriter.flush();

            StringBuilder outputStringBuilder = new StringBuilder();
            String outputLine;

            while ((outputLine = bufferedReader.readLine()) != null) {
                outputStringBuilder.append(outputLine);
            }

//            if (inputStream.available() == 0 && process.isAlive()) {
//                //程序未停止
//                res.setRuntime(stopWatch.getTotalTimeMillis());
//                res.setExitValue(-1);
//                return res;
//            }

            int exitValue = process.waitFor(); //等待程序执行完成，获取退出码

            stopWatch.stop(); // 结束计时
            res.setRuntime(stopWatch.getLastTaskTimeMillis());
            res.setExitValue(exitValue);
            res.setMessage(outputStringBuilder.toString());
            if (exitValue != 0)
                res.setErrorMessage(errorMessage(process));
        } catch (Exception e) {
            e.printStackTrace();
        }
        return res;
    }

    private static String errorMessage(Process process) throws IOException {
        BufferedReader errorBufferedReader = new BufferedReader(new InputStreamReader(process.getErrorStream())); //得到控制台错误输出流
        StringBuilder errorOutputStringBuilder = new StringBuilder(); // 编译错误信息
        String errorOutputLine;
        while ((errorOutputLine = errorBufferedReader.readLine()) != null) {
            errorOutputStringBuilder.append(errorOutputLine).append("\n");
        }
        return errorOutputStringBuilder.toString();
    }
}
