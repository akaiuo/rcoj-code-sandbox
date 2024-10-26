package com.whoj.codesandbox.model;

import lombok.Data;

/**
 * 题目用例
 */
@Data
public class JudgeInfo {

    /**
     * 消耗时间 (ms)
     */
    private Long time;

    /**
     * 消耗空间 (kB)
     */
    private Long memory;

    /**
     * 程序执行信息
     */
    private String message;

}
