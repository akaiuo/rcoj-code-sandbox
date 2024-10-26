package com.whoj.codesandbox.model;

import lombok.Data;

import java.util.List;

/**
 * 进程执行信息
 */
@Data
public class ExecuteMessage {

    private Integer exitValue;

    private String message;

    private String errorMessage;

    private Long runtime;
}
