package com.whoj.codesandbox.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExecuteCodeResponse {

    /**
     * 输出结果
     */
    private List<String> outputList;

    /**
     * 接口信息
     */
    private String message;

    /**
     * 执行状态
     */
    private Integer status;

    /**
     * 错误输出信息
     */
    private List<String> errorOutputList;

    /**
     * 执行时间
     */
    private List<Long> timeList;

    /**
     * 退出码
     */
    private List<Integer> exitValueList;

    /**
     * 消耗内存
     */
    private List<Long> memoList;
}
