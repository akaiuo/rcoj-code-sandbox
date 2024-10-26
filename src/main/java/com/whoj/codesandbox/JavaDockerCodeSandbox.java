package com.whoj.codesandbox;

import cn.hutool.core.io.FileUtil;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.command.*;
import com.github.dockerjava.api.exception.NotFoundException;
import com.github.dockerjava.api.model.*;
import com.github.dockerjava.core.command.ExecStartResultCallback;
import com.whoj.codesandbox.enums.ExecuteStateEnum;
import com.whoj.codesandbox.model.ExecuteCodeRequest;
import com.whoj.codesandbox.model.ExecuteCodeResponse;
import com.whoj.codesandbox.utils.DockerClientUtil;
import org.springframework.stereotype.Service;
import org.springframework.util.StopWatch;

import java.io.*;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class JavaDockerCodeSandbox extends JavaCodeSandboxTemplate{

    private static final String GLOBAL_CODE_DIR_NAME = "tmpCode";

    private static final String GLOBAL_JAVA_CLASS_NAME = "Main.java";

    private static final String IMAGE_NAME = "openjdk:17-jdk-alpine";

    private static final String VOLUME_PATH = "/sandbox-volume";

    private final DockerClient dockerClient = DockerClientUtil.openDockerClient();

    private static final int SLEEP_TIME = 1000;

    // 在程序启动时拉取镜像并创建容器

    public static void main(String[] args) {
        ExecuteCodeRequest executeCodeRequest = ExecuteCodeRequest.builder()
                .code("""
                        import java.util.Scanner;
                        import java.io.*;

                        public class Main {
                            public static void main(String[] args) throws InterruptedException{
                                Scanner sc = new Scanner(System.in);
                                int a = sc.nextInt();
                                int b = sc.nextInt();
                                System.out.println(a + b);
                            }
                        }
                        """)
                .inputList(Arrays.asList("1 2\n", "2 3\n"))
                .lang("java")
                .time(500L)
                .build();
        JavaDockerCodeSandbox javaNativeCodeSandbox = new JavaDockerCodeSandbox();
        ExecuteCodeResponse executeCodeResponse = javaNativeCodeSandbox.executeCode(executeCodeRequest);
        System.out.println("executeCodeResponse => " + executeCodeResponse);
    }

    @Override
    public ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest) {
        List<String> inputList = executeCodeRequest.getInputList();
        String code = executeCodeRequest.getCode();

        // 1.将用户提交的代码生成一个文件，这里保存到tmpCode目录下
        File userCodeFile = super.createFile(code);

        // 2.编译代码，得到 class文件
        ExecuteCodeResponse executeCodeResponse = super.compileFile(userCodeFile);
        if (executeCodeResponse.getStatus().equals(ExecuteStateEnum.COMPILE_ERROR.getValue())) {
            return executeCodeResponse;
        }

        // 3.上传编译文件，创建容器
        HostConfig hostConfig = new HostConfig();
        hostConfig.setBinds(new Bind(userCodeFile.getParentFile().getPath(), new Volume(VOLUME_PATH))); //将本地目录挂载在容器目录中
        hostConfig.withCpuCount(1L);
        hostConfig.withMemory(1024 * 1024 * 1024L);
        hostConfig.withMemorySwap(0L); // 阻止内存交换，提高稳定性
        CreateContainerCmd containerCmd = dockerClient
                .createContainerCmd(IMAGE_NAME)
                .withNetworkDisabled(true) // 禁用网路
                .withReadonlyRootfs(true) // 不能向根目录写文件
                .withHostConfig(hostConfig)
                .withAttachStderr(true)
                .withAttachStdin(true)
                .withAttachStdout(true)
                .withTty(true);

        CreateContainerResponse createContainerResponse;
        try {
            createContainerResponse = containerCmd.exec();
        } catch (NotFoundException e) {
            // 若没有镜像文件，等待下载
            System.out.println("未找到镜像文件：" + IMAGE_NAME + "\n准备下载...");
            downloadImage();
            createContainerResponse = containerCmd.exec();
        }

        String containerId = createContainerResponse.getId();

        // 启动容器
        dockerClient.startContainerCmd(containerId).exec();

        // 4. 进入容器，执行java命令，获取执行结果
        List<String> outputList = new LinkedList<>();
        List<String> errorOutputList = new LinkedList<>();
        List<Long> timeList = new LinkedList<>();
        List<Integer> exitValueList = new LinkedList<>();
        List<Long> memoList = new LinkedList<>();

        final Long[] maxMemo = {0L};
        String[] cmdArr = new String[]{"java", "-cp", VOLUME_PATH, "Main"};
        for (String input : inputList) {
            // 创建java程序
            ExecCreateCmdResponse execCreateCmdResponse = dockerClient.execCreateCmd(containerId)
                    .withCmd(cmdArr)
                    .withAttachStderr(true)
                    .withAttachStdin(true)
                    .withAttachStdout(true)
                    .exec();
            String execId = execCreateCmdResponse.getId(); // 执行码

            // 5. 获取执行状态
            Thread thread = new Thread(new Runnable() {
                @Override
                public void run() {
                    memoList.add(maxMemo[0] / 1024);
                }
            });
            StatsCmd statsCmd = dockerClient.statsCmd(containerId);
            ResultCallback<Statistics> statisticsResultCallback = statsCmd.exec(new ResultCallback<Statistics>() {
                @Override
                public void onNext(Statistics statistics) {
                    maxMemo[0] = Math.max(maxMemo[0], statistics.getMemoryStats().getUsage());
                }

                @Override
                public void close() {

                }

                @Override
                public void onStart(Closeable closeable) {

                }

                @Override
                public void onError(Throwable throwable) {

                }

                @Override
                public void onComplete() {

                }
            });
            statsCmd.exec(statisticsResultCallback);

            StopWatch stopwatch = new StopWatch();
            StringBuilder sb = new StringBuilder();
            StringBuilder sbErr = new StringBuilder();
            // 启动java程序
            ExecStartResultCallback execStartResultCallback = new ExecStartResultCallback() {
                @Override
                public void onNext(Frame frame) {
                    StreamType streamType = frame.getStreamType();
                    if (StreamType.STDERR.equals(streamType)) {
                        sbErr.append(new String(frame.getPayload()));
                    } else {
                        sb.append(new String(frame.getPayload()));
                    }
                    super.onNext(frame);
                }

                @Override
                public void onComplete() {
                    // 程序在正常退出时会执行此方法，若超时打断则不会执行
                    stopwatch.stop(); // 结束计时
                    super.onComplete();
                }
            };
            try {
                // 创建管道输入流和输出流
                PipedInputStream inputStream = new PipedInputStream(); // 判题输入
                PipedOutputStream outputStream = new PipedOutputStream(inputStream);
                // 将内容写入输出流
                outputStream.write(input.getBytes());
                outputStream.flush();
                outputStream.close();
                stopwatch.start();
                maxMemo[0] = 0L;
                dockerClient.execStartCmd(execId).withStdIn(inputStream).exec(execStartResultCallback).awaitCompletion(executeCodeRequest.getTime(), TimeUnit.MILLISECONDS);
                // Thread.sleep(SLEEP_TIME); // 直接睡觉，等待内存获取
                memoList.add(maxMemo[0]); // TODO 内存获取问题：？子线程更新内存，在子线程更新之前，maxMemo[0]已经添加到列表中？考虑使用同步锁
                outputList.add(sb.toString());
                errorOutputList.add(sbErr.toString());
                if (stopwatch.isRunning()) {
                    stopwatch.stop();
                    timeList.add(executeCodeRequest.getTime());
                    exitValueList.add(-2);
                }else {
                    if (stopwatch.getLastTaskTimeMillis() >= executeCodeRequest.getTime()) {
                        timeList.add(executeCodeRequest.getTime());
                        exitValueList.add(-2);
                    }else {
                        timeList.add(stopwatch.getLastTaskTimeMillis());
                        exitValueList.add(0);
                    }
                }
            } catch (Exception e) {
                System.out.println("程序执行异常");
                exitValueList.add(-1);
                throw new RuntimeException(e);
            }
        }

        // 5.删除文件及容器
        dockerClient.stopContainerCmd(containerId).exec(); //停止容器
        dockerClient.removeContainerCmd(containerId).withForce(true).exec(); //删除容器

        // 删除本地代码文件
        super.deleteFile(userCodeFile.getParentFile().getPath());

        return ExecuteCodeResponse.builder()
                .outputList(outputList)
                .errorOutputList(errorOutputList)
                .timeList(timeList)
                .memoList(memoList)
                .exitValueList(exitValueList)
                .status(ExecuteStateEnum.SUCCESS.getValue())
                .build();
    }

    /**
     * 下载镜像
     */
    private void downloadImage() {
        PullImageCmd pullImageCmd = dockerClient.pullImageCmd(IMAGE_NAME);
        PullImageResultCallback pullImageResultCallback = new PullImageResultCallback() {
            @Override
            public void onNext(PullResponseItem item) {
                System.out.println("下载镜像：" + item.getStatus());
                super.onNext(item);
            }
        };
        try {
            pullImageCmd.exec(pullImageResultCallback).awaitCompletion();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        System.out.println("下载完成");
    }
}
