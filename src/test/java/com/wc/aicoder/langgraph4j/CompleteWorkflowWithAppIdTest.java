package com.wc.aicoder.langgraph4j;

import com.wc.aicoder.langgraph4j.model.QualityResult;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class CompleteWorkflowWithAppIdTest {

    @Test
    void testCompleteWorkflowWithAppId() {
        // 创建工作流实例
        CodeGenWorkflow codeGenWorkflow = new CodeGenWorkflow();
        
        // 测试提示词，包含appId
        long testAppId = System.currentTimeMillis();
        String testPrompt = "appId: " + testAppId + ", prompt: 生成一个简单的Vue商品页面，包含商品列表和详情展示";
        
        // 执行完整工作流
        WorkflowContext resultContext = codeGenWorkflow.executeWorkflow(testPrompt);
        
        // 验证工作流执行结果
        assertNotNull(resultContext, "工作流执行结果不能为空");
        
        // 验证appId是否正确设置
        Long appId = resultContext.getAppId();
        assertNotNull(appId, "appId不能为空");
        assertEquals(testAppId, appId, "appId应该与传入的一致");
        System.out.println("使用的appId: " + appId);
        
        // 验证代码生成
        String generatedCodeDir = resultContext.getGeneratedCodeDir();
        assertNotNull(generatedCodeDir, "生成代码目录不能为空");
        System.out.println("生成代码目录: " + generatedCodeDir);
        
        // 验证质量检查
        QualityResult qualityResult = resultContext.getQualityResult();
        assertNotNull(qualityResult, "质量检查结果不能为空");
        System.out.println("质量检查结果: " + qualityResult);
        
        // 验证是否生成了文件
        java.io.File dir = new java.io.File(generatedCodeDir);
        assertTrue(dir.exists() && dir.isDirectory(), "生成代码目录应该存在");
        java.io.File[] files = dir.listFiles();
        assertNotNull(files, "生成代码目录应该包含文件");
        assertTrue(files.length > 0, "生成代码目录应该包含至少一个文件");
        
        // 打印生成的文件
        System.out.println("生成的文件:");
        for (java.io.File file : files) {
            System.out.println("- " + file.getName());
        }
        
        // 验证质量检查是否通过
        // 注意：由于AI生成的代码可能存在一些问题，质量检查可能会失败
        // 但我们至少应该验证质量检查被执行了
        assertNotNull(qualityResult.getIsValid(), "质量检查结果应该包含有效性判断");
        System.out.println("质量检查是否通过: " + qualityResult.getIsValid());
        
        if (!qualityResult.getIsValid() && qualityResult.getErrors() != null) {
            System.out.println("质量检查错误:");
            for (String error : qualityResult.getErrors()) {
                System.out.println("- " + error);
            }
        }
        
        // 验证工作流执行完成
        System.out.println("完整工作流测试完成！");
    }
}
