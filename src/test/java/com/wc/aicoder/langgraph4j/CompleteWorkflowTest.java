package com.wc.aicoder.langgraph4j;

import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.NodeOutput;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SpringBootTest
public class CompleteWorkflowTest {

    private static final long TEST_APP_ID = 9999999999L;

    @Test
    public void testCompleteWorkflow() throws Exception {
        System.out.println("=== 开始完整工作流测试 ===");
        
        // 创建工作流实例
        CodeGenWorkflow workflowInstance = new CodeGenWorkflow();
        
        // 构建工作流
        CompiledGraph<MessagesState<String>> workflow = workflowInstance.createWorkflow();
        
        // 初始化上下文
        WorkflowContext initialContext = WorkflowContext.builder()
                .originalPrompt("创建一个简单的Vue项目，包含首页和关于页面")
                .appId(TEST_APP_ID)
                .currentStep("初始化")
                .build();
        
        // 执行工作流
        System.out.println("执行工作流...");
        WorkflowContext resultContext = null;
        int stepCounter = 1;
        for (NodeOutput<MessagesState<String>> step : workflow.stream(
                Map.of(WorkflowContext.WORKFLOW_CONTEXT, initialContext))) {
            System.out.println("----第" + stepCounter + "步完成----");
            WorkflowContext currentContext = WorkflowContext.getContext(step.state());
            if (currentContext != null) {
                System.out.println("  当前步骤: " + currentContext.getCurrentStep());
                resultContext = currentContext;
            }
            stepCounter++;
        }
        
        // 检查结果
        System.out.println("=== 工作流执行完成 ===");
        
        // 检查生成的文件
        if (resultContext != null) {
            String generatedCodeDir = resultContext.getGeneratedCodeDir();
            System.out.println("生成的代码目录: " + generatedCodeDir);
            
            if (generatedCodeDir != null) {
                File dir = new File(generatedCodeDir);
                if (dir.exists() && dir.isDirectory()) {
                    List<String> files = listFiles(dir, "");
                    System.out.println("生成的文件列表:");
                    for (String file : files) {
                        System.out.println("  - " + file);
                    }
                    System.out.println("共生成 " + files.size() + " 个文件");
                } else {
                    System.out.println("代码目录不存在或不是目录");
                }
            } else {
                System.out.println("未生成代码目录");
            }
        } else {
            System.out.println("工作流执行失败，没有结果上下文");
        }
        
        System.out.println("=== 完整工作流测试完成 ===");
    }
    
    private List<String> listFiles(File directory, String prefix) {
        List<String> files = new ArrayList<>();
        File[] fileList = directory.listFiles();
        if (fileList != null) {
            for (File file : fileList) {
                if (file.isFile()) {
                    files.add(prefix + file.getName());
                } else if (file.isDirectory()) {
                    files.addAll(listFiles(file, prefix + file.getName() + File.separator));
                }
            }
        }
        return files;
    }
}
