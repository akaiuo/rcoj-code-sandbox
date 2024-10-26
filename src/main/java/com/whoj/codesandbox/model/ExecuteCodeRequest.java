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
public class ExecuteCodeRequest {

    /**
     * 输入样例
     */
    private List<String> inputList;

    /**
     * 程序代码
     */
    private String code;

    /**
     * 程序语言
     */
    private String lang;

    /**
     * 时间限制
     */
    private Long time;
}
