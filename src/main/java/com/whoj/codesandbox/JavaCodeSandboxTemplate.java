package com.whoj.codesandbox;

import cn.hutool.core.io.FileUtil;
import com.whoj.codesandbox.enums.ExecuteStateEnum;
import com.whoj.codesandbox.model.ExecuteCodeRequest;
import com.whoj.codesandbox.model.ExecuteCodeResponse;
import com.whoj.codesandbox.model.ExecuteMessage;
import com.whoj.codesandbox.utils.ProcessUtils;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;

@Slf4j
public abstract class JavaCodeSandboxTemplate implements CodeSandbox{
    private static final String GLOBAL_CODE_DIR_NAME = "tmpCode";

    private static final String GLOBAL_JAVA_CLASS_NAME = "Main.java";

    /**
     * 执行沙箱
     * @param executeCodeRequest 执行请求
     * @return 执行结果
     */
    public ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest) {
        List<String> inputList = executeCodeRequest.getInputList();
        String code = executeCodeRequest.getCode();

        // 1.将用户提交的代码生成一个文件，这里保存到tmpCode目录下
        File userCodeFile = createFile(code);

        // 2.编译代码，得到 class文件
        ExecuteCodeResponse compileRes = compileFile(userCodeFile);

        // 3.执行程序，得到输出结果
        ExecuteCodeResponse executeCodeResponse = executeFile(userCodeFile.getParentFile(), inputList, executeCodeRequest.getTime());

        // 4.文件清理
        boolean isDelete = deleteFile(userCodeFile.getParentFile().getPath());
        System.out.println(isDelete ? "删除成功" : "删除失败");
        return executeCodeResponse;
    }

    /**
     * 创建代码文件到本地
     * @param code 用户上传的代码
     * @return 文件
     */
    public File createFile(String code) {
        String userDir = System.getProperty("user.dir");
        String globalCodePathName = userDir + File.separator + GLOBAL_CODE_DIR_NAME; // 这里分隔符使用 File.separator，兼容linux系统
        if (FileUtil.exist(globalCodePathName)) {
            FileUtil.mkdir(globalCodePathName);
        }
        // 把用户的代码隔离存放，因为一个目录下不能存在多个 Main.java
        String userCodeParentPath = globalCodePathName + File.separator + UUID.randomUUID();
        String userCodePath = userCodeParentPath + File.separator + GLOBAL_JAVA_CLASS_NAME;
        return FileUtil.writeString(code, userCodePath, StandardCharsets.UTF_8);
    }

    /**
     * 编译代码文件
     * @param userCodeFile 文件
     * @return 编译结果
     */
    public ExecuteCodeResponse compileFile(File userCodeFile) {
        String compileCmd = String.format("javac -encoding utf-8 %s", userCodeFile.getAbsolutePath());
        Process compileProcess = null;
        try {
            compileProcess = Runtime.getRuntime().exec(compileCmd);
            ExecuteMessage compileMessage = ProcessUtils.getProcessMessage(compileProcess);
            if (compileMessage.getExitValue() != 0) {
                return ExecuteCodeResponse.builder()
                        .message(compileMessage.getErrorMessage())
                        .status(ExecuteStateEnum.COMPILE_ERROR.getValue())
                        .build();
            }
        } catch (IOException e) {
            return ExecuteCodeResponse.builder()
                    .message(e.toString())
                    .status(ExecuteStateEnum.SYSTEM_ERROR.getValue())
                    .build();
        }
        return ExecuteCodeResponse.builder().status(ExecuteStateEnum.SUCCESS.getValue()).build();
    }

    /**
     * 执行代码文件
     * @param userCodeParentPath 文件目录
     * @param inputList 输入用例列表
     * @param time 最大执行时间（超时时间）
     * @return 执行结果
     */
    public ExecuteCodeResponse executeFile(File userCodeParentPath, List<String> inputList, long time) {
        List<String> outputList = new LinkedList<>();
        List<String> errorOutputList = new LinkedList<>();
        List<Long> timeList = new LinkedList<>();
        List<Integer> exitValueList = new LinkedList<>();

        ExecuteCodeResponse res = new ExecuteCodeResponse();
        Thread t1 = Thread.currentThread();
        for (String input : inputList) {
            String runCmd = String.format("java -Dfile.encoding=UTF-8 -cp %s -Djava.security=DefaultSecurityManager Main\n", userCodeParentPath);
            try {
                Process runProcess = Runtime.getRuntime().exec(runCmd);
                Thread t2 = new Thread(() -> {
                    ExecuteMessage runMessage = ProcessUtils.runProcessMessage(runProcess, input, time);
                    outputList.add(runMessage.getMessage());
                    errorOutputList.add(runMessage.getErrorMessage());
                    timeList.add(runMessage.getRuntime());
                    exitValueList.add(runMessage.getExitValue());
                    t1.interrupt();
                });
                t2.start();
                Thread.sleep(time);
                if (t2.isAlive()) {
                    t2.interrupt();
                    outputList.add(null);
                    errorOutputList.add("TLE");
                    timeList.add(time);
                    exitValueList.add(-2);
                }

            } catch (IOException e) {
                return ExecuteCodeResponse.builder()
                        .message(e.toString())
                        .status(ExecuteStateEnum.SYSTEM_ERROR.getValue())
                        .build();
            } catch (InterruptedException ignored) {
                // 打断异常，用于超时控制，此处不做处理
            }
        }
        return ExecuteCodeResponse.builder()
                .outputList(outputList)
                .errorOutputList(errorOutputList)
                .timeList(timeList)
                .exitValueList(exitValueList)
                .status(ExecuteStateEnum.SUCCESS.getValue())
                .build();
    }

    public boolean deleteFile(String userCodeParentPath) {
        try {
            if (FileUtil.exist(userCodeParentPath)) {
                FileUtil.del(userCodeParentPath);
                return true;
            }
        }catch (Exception e) {
            return false;
        }
        return true;
    }
}
