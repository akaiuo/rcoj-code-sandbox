package com.whoj.codesandbox;

import cn.hutool.core.io.FileUtil;
import com.whoj.codesandbox.enums.ExecuteStateEnum;
import com.whoj.codesandbox.model.ExecuteCodeRequest;
import com.whoj.codesandbox.model.ExecuteCodeResponse;
import com.whoj.codesandbox.model.ExecuteMessage;
import com.whoj.codesandbox.utils.ProcessUtils;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;

public class JavaNativeCodeSandbox extends JavaCodeSandboxTemplate{

    private static final String GLOBAL_CODE_DIR_NAME = "tmpCode";

    private static final String GLOBAL_JAVA_CLASS_NAME = "Main.java";

    public static void main(String[] args) {
        ExecuteCodeRequest executeCodeRequest = ExecuteCodeRequest.builder()
                .code("""
                        import java.util.Scanner;
                        import java.io.*;

                        public class Main {
                            public static void main(String[] args) {
                                Scanner sc = new Scanner(System.in);
                                int a = sc.nextInt();
                                int b = sc.nextInt();
                                try {
                                    File d = new File("Main1.java");
                                    FileWriter fw = new FileWriter(d);
                                    fw.write("");
                                    fw.flush();
                                    FileReader fr = new FileReader(d);
                                    char[] ch = new char[10];
                                    System.out.println(fr.read(ch));
                                } catch (IOException e) {
                                    throw new RuntimeException(e);
                                }
                                sc.nextInt();
                                System.out.println(a + b);
                            }
                        }""")
                .inputList(Arrays.asList("1 2\n", "99\n \t99\n", "12     32\n", "13 25 42\n"))
                .lang("java")
                .time(400L)
                .build();
        JavaNativeCodeSandbox javaNativeCodeSandbox = new JavaNativeCodeSandbox();
        ExecuteCodeResponse executeCodeResponse = javaNativeCodeSandbox.executeCode(executeCodeRequest);
        System.out.println("executeCodeResponse => " + executeCodeResponse);
        return;
    }

    public ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest) {
        return super.executeCode(executeCodeRequest);
    }
}
