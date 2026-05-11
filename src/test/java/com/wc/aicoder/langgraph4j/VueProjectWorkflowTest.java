package com.wc.aicoder.langgraph4j;

import com.wc.aicoder.langgraph4j.ai.CodeQualityCheckService;
import com.wc.aicoder.langgraph4j.model.QualityResult;
import com.wc.aicoder.ai.tools.FileReadTool;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Vue项目工作流测试类
 * 使用现有的工作流节点测试完整的Vue项目生成和质量检查过程
 */
@Slf4j
@SpringBootTest
public class VueProjectWorkflowTest {

    private CodeGenWorkflow codeGenWorkflow;

    @Autowired
    private CodeQualityCheckService codeQualityCheckService;

    @Autowired
    private FileReadTool fileReadTool;

    private static final long TEST_APP_ID = 1775650000001L;
    private static final String PROJECT_DIR = System.getProperty("user.dir") + "/tmp/code_output/vue_project_" + TEST_APP_ID;

    @Test
    public void testVueProjectWorkflow() throws InterruptedException, IOException {
        log.info("开始Vue项目工作流测试");

        // 初始化CodeGenWorkflow
        codeGenWorkflow = new CodeGenWorkflow();

        // 步骤1: 清理旧的测试目录
        cleanupTestDirectory();

        // 步骤2: 执行工作流（失败即失败）
        executeWorkflowOrFail();

        // 步骤3: 验证生成的Vue项目
        verifyVueProject();

        // 步骤4: 执行代码质量检查
        performQualityCheckAndAssert();

        log.info("Vue项目工作流测试完成");
    }

    /**
     * 清理旧的测试目录
     */
    private void cleanupTestDirectory() throws IOException {
        Path projectPath = Paths.get(PROJECT_DIR);
        if (Files.exists(projectPath)) {
            Files.walk(projectPath)
                    .sorted((a, b) -> b.compareTo(a))
                    .forEach(path -> {
                        try {
                            Files.delete(path);
                        } catch (IOException e) {
                            log.warn("删除文件失败: {}", path, e);
                        }
                    });
        }
        log.info("清理测试目录完成");
    }

    /**
     * 执行工作流
     */
    private void executeWorkflowOrFail() throws InterruptedException {
        log.info("开始执行工作流");

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<String> workflowError = new AtomicReference<>();
        AtomicReference<Boolean> workflowCompleted = new AtomicReference<>(false);

        codeGenWorkflow.executeWorkflowWithFlux("创建一个商品展示Vue项目，包含首页和关于页面以及购物车入口", TEST_APP_ID)
                .subscribe(
                        response -> {
                            log.info("工作流响应: {}", response);
                            if (response.contains("event: workflow_error")) {
                                workflowError.set(response);
                            }
                            if (response.contains("event: workflow_completed")) {
                                workflowCompleted.set(true);
                            }
                        },
                        error -> {
                            log.error("工作流执行失败: ", error);
                            workflowError.set(error.getMessage());
                            latch.countDown();
                        },
                        latch::countDown
                );

        boolean completed = latch.await(5, TimeUnit.MINUTES);
        assertTrue(completed, "工作流执行超时");
        assertNull(workflowError.get(), "工作流发生错误: " + workflowError.get());
        assertTrue(Boolean.TRUE.equals(workflowCompleted.get()), "未收到 workflow_completed 事件");
        log.info("工作流执行完成且通过");
    }

    /**
     * 验证生成的Vue项目
     */
    private void verifyVueProject() throws IOException {
        log.info("验证生成的Vue项目");

        // 检查所有必要的文件是否存在
        String[] requiredFiles = {
            "index.html",
            "package.json",
            "vite.config.js",
            "src/main.js",
            "src/App.vue",
            "src/router/index.js",
            "src/pages/Home.vue",
            "src/pages/About.vue"
        };

        int existingFileCount = 0;
        for (String file : requiredFiles) {
            Path filePath = Paths.get(PROJECT_DIR, file);
            if (Files.exists(filePath)) {
                existingFileCount++;
                log.info("文件存在: {}", file);
                // 读取文件内容，验证文件不为空
                String content = Files.readString(filePath);
                assertNotNull(content, "文件内容为空: " + file);
                assertFalse(content.isEmpty(), "文件内容为空字符串: " + file);
                log.info("文件内容不为空: {}, 大小: {} 字节", file, content.length());
            } else {
                fail("文件不存在: " + file);
            }
        }
        assertEquals(requiredFiles.length, existingFileCount, "生成文件数不完整");

        // 增加语义断言，防止模板化产物通过
        String semanticContent = Files.readString(Paths.get(PROJECT_DIR, "src/pages/Home.vue"))
                + Files.readString(Paths.get(PROJECT_DIR, "src/pages/About.vue"))
                + Files.readString(Paths.get(PROJECT_DIR, "src/App.vue"));
        String normalized = semanticContent.toLowerCase();
        boolean semanticOk = normalized.contains("商品")
                || normalized.contains("product")
                || normalized.contains("price")
                || normalized.contains("购物车")
                || normalized.contains("cart");
        assertTrue(semanticOk, "生成内容缺少商品业务语义，疑似模板化");

        log.info("Vue项目验证完成");
    }

    /**
     * 执行代码质量检查
     */
    private void performQualityCheckAndAssert() {
        log.info("开始执行代码质量检查");

        // 读取所有文件内容
        StringBuilder codeContent = new StringBuilder();

        try {
            // 读取index.html
            String indexHtml = fileReadTool.readFile("index.html", String.valueOf(TEST_APP_ID));
            codeContent.append("=== index.html ===\n").append(indexHtml).append("\n\n");

            // 读取package.json
            String packageJson = fileReadTool.readFile("package.json", String.valueOf(TEST_APP_ID));
            codeContent.append("=== package.json ===\n").append(packageJson).append("\n\n");

            // 读取vite.config.js
            String viteConfig = fileReadTool.readFile("vite.config.js", String.valueOf(TEST_APP_ID));
            codeContent.append("=== vite.config.js ===\n").append(viteConfig).append("\n\n");

            // 读取src/main.js
            String mainJs = fileReadTool.readFile("src/main.js", String.valueOf(TEST_APP_ID));
            codeContent.append("=== src/main.js ===\n").append(mainJs).append("\n\n");

            // 读取src/App.vue
            String appVue = fileReadTool.readFile("src/App.vue", String.valueOf(TEST_APP_ID));
            codeContent.append("=== src/App.vue ===\n").append(appVue).append("\n\n");

            // 读取src/router/index.js
            String routerIndex = fileReadTool.readFile("src/router/index.js", String.valueOf(TEST_APP_ID));
            codeContent.append("=== src/router/index.js ===\n").append(routerIndex).append("\n\n");

            // 读取src/pages/Home.vue
            String homeVue = fileReadTool.readFile("src/pages/Home.vue", String.valueOf(TEST_APP_ID));
            codeContent.append("=== src/pages/Home.vue ===\n").append(homeVue).append("\n\n");

            // 读取src/pages/About.vue
            String aboutVue = fileReadTool.readFile("src/pages/About.vue", String.valueOf(TEST_APP_ID));
            codeContent.append("=== src/pages/About.vue ===\n").append(aboutVue).append("\n\n");

            log.info("成功读取代码内容，长度：{} 字符", codeContent.length());

            // 执行质量检查
            QualityResult result = codeQualityCheckService.check(codeContent.toString());

            log.info("代码质量检查完成 - 是否通过：{}", result.getIsValid());
            assertNotNull(result, "质量检查返回为空");
            assertTrue(Boolean.TRUE.equals(result.getIsValid()),
                    "质量检查未通过: " + (result.getErrors() == null ? "unknown" : String.join("; ", result.getErrors())));
            log.info("代码质量检查通过");

        } catch (Exception e) {
            fail("执行代码质量检查失败: " + e.getMessage());
        }

        log.info("代码质量检查完成");
    }
}
