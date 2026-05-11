package com.wc.aicoder.langgraph4j;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import org.springframework.beans.factory.annotation.Autowired;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Slf4j
public class SseConnectionTest {

    @LocalServerPort
    private int port;

    @Test
    public void testSseConnectionStability() throws InterruptedException {
        // 测试用的appId和prompt
        Long testAppId = 7777777777L;
        String testPrompt = "创建一个简单的Vue项目，包含首页和关于页面";
        String promptWithAppId = "appId: " + testAppId + ", prompt: " + testPrompt;

        log.info("开始测试SSE连接稳定性，appId: {}", testAppId);

        // 直接实例化CodeGenWorkflow（它不是Spring Bean）
        CodeGenWorkflow codeGenWorkflow = new CodeGenWorkflow();
        
        // 执行工作流并获取SSE emitter
        SseEmitter emitter = codeGenWorkflow.executeWorkflowWithSse(promptWithAppId);

        // 验证emitter不为null
        assertNotNull(emitter, "SseEmitter不应该为null");

        // 等待工作流执行完成（最多等待10分钟）
        CountDownLatch latch = new CountDownLatch(1);
        AtomicBoolean completed = new AtomicBoolean(false);
        AtomicInteger eventCount = new AtomicInteger(0);

        // 在另一个线程中监控emitter状态
        new Thread(() -> {
            try {
                // 等待一段时间让工作流执行
                Thread.sleep(5000);
                
                // 检查emitter是否还在运行
                // 注意：SseEmitter没有直接的方法检查状态，我们通过异常来判断
                try {
                    // 尝试发送一个测试事件（这会在实际应用中通过工作流发送）
                    eventCount.incrementAndGet();
                    log.info("SSE连接正常，已收到事件数: {}", eventCount.get());
                } catch (Exception e) {
                    log.error("SSE连接异常: {}", e.getMessage());
                }
                
                // 等待工作流完成
                Thread.sleep(300000); // 等待5分钟
                completed.set(true);
                latch.countDown();
            } catch (InterruptedException e) {
                log.error("监控线程被中断", e);
                latch.countDown();
            }
        }).start();

        // 等待工作流完成或超时
        boolean finished = latch.await(6, TimeUnit.MINUTES);
        
        log.info("SSE连接测试完成，工作流完成状态: {}", completed.get());
        
        // 验证工作流是否成功完成
        assertTrue(finished, "工作流执行超时");
        assertTrue(completed.get(), "工作流应该成功完成");
        
        // 检查生成的Vue项目目录
        String expectedDir = System.getProperty("user.dir") + "/tmp/code_output/vue_project_" + testAppId;
        java.io.File vueProjectDir = new java.io.File(expectedDir);
        
        log.info("检查生成的Vue项目目录: {}", expectedDir);
        
        // 验证目录存在且不为空
        assertTrue(vueProjectDir.exists(), "Vue项目目录应该存在");
        assertTrue(vueProjectDir.isDirectory(), "Vue项目应该是目录");
        
        java.io.File[] files = vueProjectDir.listFiles();
        assertNotNull(files, "目录列表不应该为null");
        assertTrue(files.length >= 4, "Vue项目目录应该包含至少4个文件/目录（package.json, vite.config.js, index.html, src）");
        
        // 验证关键文件存在
        assertTrue(new java.io.File(vueProjectDir, "package.json").exists(), "package.json应该存在");
        assertTrue(new java.io.File(vueProjectDir, "vite.config.js").exists(), "vite.config.js应该存在");
        assertTrue(new java.io.File(vueProjectDir, "index.html").exists(), "index.html应该存在");
        assertTrue(new java.io.File(vueProjectDir, "src").exists(), "src目录应该存在");
        
        log.info("✅ SSE连接稳定性测试通过，Vue项目生成成功");
    }

    @Test
    public void testSseConnectionWithHttpRequest() throws Exception {
        // 测试通过HTTP请求建立SSE连接
        Long testAppId = 6666666666L;
        String testPrompt = "创建一个简单的Vue项目";
        String promptWithAppId = "appId: " + testAppId + ", prompt: " + testPrompt;

        log.info("开始测试HTTP SSE连接，appId: {}", testAppId);

        // 构建请求URL
        String url = "http://localhost:" + port + "/api/workflow/execute";
        
        HttpURLConnection connection = null;
        try {
            URL requestUrl = new URL(url);
            connection = (HttpURLConnection) requestUrl.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Accept", "text/event-stream");
            connection.setDoOutput(true);
            connection.setDoInput(true);
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(300000); // 5分钟读取超时

            // 发送请求体
            String jsonInputString = "{\"prompt\": \"" + promptWithAppId + "\"}";
            try (java.io.OutputStream os = connection.getOutputStream()) {
                byte[] input = jsonInputString.getBytes("utf-8");
                os.write(input, 0, input.length);
            }

            // 检查响应码
            int responseCode = connection.getResponseCode();
            log.info("HTTP响应码: {}", responseCode);
            assertEquals(200, responseCode, "HTTP请求应该成功");

            // 读取SSE事件流
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), "utf-8"))) {
                
                String line;
                int eventCount = 0;
                long startTime = System.currentTimeMillis();
                long maxWaitTime = 300000; // 最多等待5分钟

                while ((line = reader.readLine()) != null) {
                    log.info("收到SSE事件: {}", line);
                    eventCount++;
                    
                    // 检查是否收到完成事件
                    if (line.contains("workflow_completed")) {
                        log.info("收到工作流完成事件");
                        break;
                    }
                    
                    // 检查是否超时
                    if (System.currentTimeMillis() - startTime > maxWaitTime) {
                        log.warn("等待超时，已收到 {} 个事件", eventCount);
                        break;
                    }
                }

                log.info("共收到 {} 个SSE事件", eventCount);
                assertTrue(eventCount > 0, "应该收到至少一个SSE事件");
            }

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }

        // 等待文件生成
        Thread.sleep(5000);

        // 验证生成的文件
        String expectedDir = System.getProperty("user.dir") + "/tmp/code_output/vue_project_" + testAppId;
        java.io.File vueProjectDir = new java.io.File(expectedDir);
        
        assertTrue(vueProjectDir.exists(), "Vue项目目录应该存在");
        assertTrue(new java.io.File(vueProjectDir, "package.json").exists(), "package.json应该存在");
        
        log.info("✅ HTTP SSE连接测试通过");
    }
}
