package com.wc.aicoder.langgraph4j;

import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Slf4j
public class WorkflowAppIdFixTest {

    @Test
    public void testAppIdPassingInFluxWorkflow() throws InterruptedException {
        // 测试用的appId
        Long testAppId = 9876543210L;
        String testPrompt = "创建一个简单的Vue项目，包含首页和关于页面";
        
        // 构造带有appId的prompt
        String promptWithAppId = "appId: " + testAppId + ", prompt: " + testPrompt;
        
        CodeGenWorkflow workflow = new CodeGenWorkflow();
        CountDownLatch latch = new CountDownLatch(1);
        
        // 执行工作流
        workflow.executeWorkflowWithFlux(promptWithAppId)
                .doOnComplete(() -> {
                    log.info("工作流执行完成");
                    latch.countDown();
                })
                .doOnError(error -> {
                    log.error("工作流执行失败: {}", error.getMessage());
                    latch.countDown();
                })
                .subscribe(
                        event -> log.info("收到事件: {}", event),
                        error -> log.error("订阅错误: {}", error.getMessage()),
                        () -> log.info("订阅完成")
                );
        
        // 等待工作流执行完成，最多等待5分钟
        boolean completed = latch.await(5, TimeUnit.MINUTES);
        assertTrue(completed, "工作流执行超时");
        
        // 检查生成的Vue项目目录
        String expectedDir = System.getProperty("user.dir") + "/tmp/code_output/vue_project_" + testAppId;
        File vueProjectDir = new File(expectedDir);
        
        log.info("检查生成的Vue项目目录: {}", expectedDir);
        
        // 验证目录存在
        assertTrue(vueProjectDir.exists(), "Vue项目目录不存在");
        assertTrue(vueProjectDir.isDirectory(), "Vue项目目录不是目录");
        
        // 验证目录不为空
        File[] files = vueProjectDir.listFiles();
        assertNotNull(files, "目录列表获取失败");
        assertTrue(files.length > 0, "Vue项目目录为空");
        
        // 验证关键文件存在
        File packageJson = new File(vueProjectDir, "package.json");
        File indexHtml = new File(vueProjectDir, "index.html");
        File srcDir = new File(vueProjectDir, "src");
        
        assertTrue(packageJson.exists(), "package.json文件不存在");
        assertTrue(indexHtml.exists(), "index.html文件不存在");
        assertTrue(srcDir.exists() && srcDir.isDirectory(), "src目录不存在");
        
        // 验证src目录下的文件
        File[] srcFiles = srcDir.listFiles();
        assertNotNull(srcFiles, "src目录列表获取失败");
        assertTrue(srcFiles.length > 0, "src目录为空");
        
        log.info("Vue项目生成成功，目录包含 {} 个文件/目录", files.length);
        for (File file : files) {
            log.info("  - {}", file.getName());
        }
    }
    
    @Test
    public void testAppIdPassingInSyncWorkflow() {
        // 测试用的appId
        Long testAppId = 1234567890L;
        String testPrompt = "创建一个简单的Vue项目，包含首页和关于页面";
        
        // 构造带有appId的prompt
        String promptWithAppId = "appId: " + testAppId + ", prompt: " + testPrompt;
        
        CodeGenWorkflow workflow = new CodeGenWorkflow();
        
        // 执行同步工作流
        WorkflowContext result = workflow.executeWorkflow(promptWithAppId);
        
        // 验证结果
        assertNotNull(result, "工作流执行结果为null");
        assertEquals(testAppId, result.getAppId(), "appId不匹配");
        
        // 检查生成的Vue项目目录
        String expectedDir = System.getProperty("user.dir") + "/tmp/code_output/vue_project_" + testAppId;
        File vueProjectDir = new File(expectedDir);
        
        log.info("检查生成的Vue项目目录: {}", expectedDir);
        
        // 验证目录存在
        assertTrue(vueProjectDir.exists(), "Vue项目目录不存在");
        assertTrue(vueProjectDir.isDirectory(), "Vue项目目录不是目录");
        
        // 验证目录不为空
        File[] files = vueProjectDir.listFiles();
        assertNotNull(files, "目录列表获取失败");
        assertTrue(files.length > 0, "Vue项目目录为空");
        
        log.info("同步工作流测试通过，Vue项目生成成功");
    }
}
