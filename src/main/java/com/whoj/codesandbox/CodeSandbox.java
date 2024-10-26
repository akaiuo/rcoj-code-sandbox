package com.whoj.codesandbox;


import com.whoj.codesandbox.model.ExecuteCodeRequest;
import com.whoj.codesandbox.model.ExecuteCodeResponse;

public interface CodeSandbox {

    ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest);
}
