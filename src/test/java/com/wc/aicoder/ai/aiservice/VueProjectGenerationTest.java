package com.wc.aicoder.ai.aiservice;

import com.wc.aicoder.core.AiCodeGeneratorFacade;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.core.publisher.Flux;

import java.io.File;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
public class VueProjectGenerationTest {

    @Autowired
    private AiCodeGeneratorFacade aiCodeGeneratorFacade;

    @Test
    public void testVueProjectGeneration() {
        log.info("开始测试Vue项目生成");
        
        // 准备测试数据
        Long appId = System.currentTimeMillis();
        String userMessage = "创建一个简单的Vue项目，包含首页和关于页面";
        
        log.info("测试参数 - appId: {}, userMessage: {}", appId, userMessage);
        
        // 调用代码生成服务
        Flux<String> codeStream = aiCodeGeneratorFacade.generateAndSaveCodeStream(
            userMessage, 
            CodeGenTypeEnum.VUE_PROJECT, 
            appId
        );
        
        // 等待生成完成，设置合理的超时时间
        log.info("等待代码生成完成...");
        
        // 尝试获取最后一个元素，如果超时则继续执行
        try {
            codeStream.blockLast(Duration.ofMinutes(10));
        } catch (Exception e) {
            log.warn("流式响应超时，可能是AI模型没有正确结束响应，但文件可能已经生成完成");
        }
        
        log.info("代码生成流程完成");
        
        // 验证生成的文件
        String outputDir = "/Users/WangChenYang/IdeaProjects/实战项目/AiCoder/tmp/code_output/vue_project_" + appId;
        File projectDir = new File(outputDir);
        
        log.info("验证生成的文件，目录: {}", outputDir);
        
        // 检查目录是否存在
        if (!projectDir.exists() || !projectDir.isDirectory()) {
            log.error("项目目录不存在，检查tmp目录结构");
            File tmpDir = new File("/Users/WangChenYang/IdeaProjects/实战项目/AiCoder/tmp");
            if (tmpDir.exists()) {
                log.info("tmp目录存在，内容: {}", java.util.Arrays.toString(tmpDir.list()));
                File codeOutputDir = new File("/Users/WangChenYang/IdeaProjects/实战项目/AiCoder/tmp/code_output");
                if (codeOutputDir.exists()) {
                    log.info("code_output目录存在，内容: {}", java.util.Arrays.toString(codeOutputDir.list()));
                } else {
                    log.error("code_output目录不存在");
                }
            } else {
                log.error("tmp目录不存在");
            }
        }
        
        assertTrue(projectDir.exists() && projectDir.isDirectory(), "项目目录不存在");
        
        // 检查关键文件是否存在
        File packageJson = new File(projectDir, "package.json");
        File viteConfig = new File(projectDir, "vite.config.js");
        File indexHtml = new File(projectDir, "index.html");
        File srcDir = new File(projectDir, "src");
        
        log.info("检查文件存在性:");
        log.info("  package.json: {}", packageJson.exists());
        log.info("  vite.config.js: {}", viteConfig.exists());
        log.info("  index.html: {}", indexHtml.exists());
        log.info("  src目录: {}", srcDir.exists() && srcDir.isDirectory());
        
        if (srcDir.exists() && srcDir.isDirectory()) {
            File mainJs = new File(srcDir, "main.js");
            File appVue = new File(srcDir, "App.vue");
            File routerDir = new File(srcDir, "router");
            
            log.info("  src/main.js: {}", mainJs.exists());
            log.info("  src/App.vue: {}", appVue.exists());
            log.info("  src/router目录: {}", routerDir.exists() && routerDir.isDirectory());
            
            if (routerDir.exists() && routerDir.isDirectory()) {
                File routerIndex = new File(routerDir, "index.js");
                log.info("  src/router/index.js: {}", routerIndex.exists());
                assertTrue(routerIndex.exists(), "src/router/index.js 文件不存在");
            }
            
            assertTrue(mainJs.exists(), "src/main.js 文件不存在");
            assertTrue(appVue.exists(), "src/App.vue 文件不存在");
        }
        
        // 断言关键文件存在
        assertTrue(packageJson.exists(), "package.json 文件不存在");
        assertTrue(viteConfig.exists(), "vite.config.js 文件不存在");
        assertTrue(indexHtml.exists(), "index.html 文件不存在");
        assertTrue(srcDir.exists() && srcDir.isDirectory(), "src 目录不存在");
        
        // 检查pages目录和页面文件
        File pagesDir = new File(srcDir, "pages");
        if (pagesDir.exists() && pagesDir.isDirectory()) {
            File homePage = new File(pagesDir, "Home.vue");
            File aboutPage = new File(pagesDir, "About.vue");
            log.info("  src/pages目录: {}", pagesDir.exists());
            log.info("  src/pages/Home.vue: {}", homePage.exists());
            log.info("  src/pages/About.vue: {}", aboutPage.exists());
            assertTrue(homePage.exists(), "src/pages/Home.vue 文件不存在");
            assertTrue(aboutPage.exists(), "src/pages/About.vue 文件不存在");
        } else {
            log.error("src/pages目录不存在");
            assertTrue(false, "src/pages 目录不存在");
        }
        
        log.info("Vue项目生成测试通过！");
    }
    
    @Test
    public void testVueProjectGenerationWithComplexRequirements() {
        log.info("开始测试复杂Vue项目生成");
        
        // 准备测试数据 - 更复杂的需求
        Long appId = System.currentTimeMillis();
        String userMessage = "创建一个Vue项目，包含以下功能：\n" +
            "1. 首页：展示欢迎信息和轮播图\n" +
            "2. 产品页：展示产品列表\n" +
            "3. 关于页：展示公司信息\n" +
            "4. 需要使用Vue Router进行路由管理\n" +
            "5. 需要响应式设计";
        
        log.info("测试参数 - appId: {}, userMessage: {}", appId, userMessage);
        
        // 调用代码生成服务
        Flux<String> codeStream = aiCodeGeneratorFacade.generateAndSaveCodeStream(
            userMessage, 
            CodeGenTypeEnum.VUE_PROJECT, 
            appId
        );
        
        // 等待生成完成
        codeStream.blockLast(Duration.ofMinutes(30));
        
        // 验证生成的文件
        String outputDir = "/Users/WangChenYang/IdeaProjects/实战项目/AiCoder/tmp/code_output/vue_project_" + appId;
        File projectDir = new File(outputDir);
        
        log.info("验证生成的文件，目录: {}", outputDir);
        
        // 检查目录是否存在
        assertTrue(projectDir.exists() && projectDir.isDirectory(), "项目目录不存在");
        
        // 检查关键文件是否存在
        File packageJson = new File(projectDir, "package.json");
        File viteConfig = new File(projectDir, "vite.config.js");
        File srcDir = new File(projectDir, "src");
        File pagesDir = new File(srcDir, "pages");
        
        log.info("检查文件存在性:");
        log.info("  package.json: {}", packageJson.exists());
        log.info("  vite.config.js: {}", viteConfig.exists());
        log.info("  src/pages: {}", pagesDir.exists());
        
        // 断言关键文件存在
        assertTrue(packageJson.exists(), "package.json 文件不存在");
        assertTrue(viteConfig.exists(), "vite.config.js 文件不存在");
        assertTrue(srcDir.exists() && srcDir.isDirectory(), "src 目录不存在");
        
        // 检查是否有页面组件
        if (pagesDir.exists() && pagesDir.isDirectory()) {
            File[] pageFiles = pagesDir.listFiles((dir, name) -> name.endsWith(".vue"));
            log.info("  页面组件数量: {}", pageFiles != null ? pageFiles.length : 0);
            assertTrue(pageFiles != null && pageFiles.length > 0, "没有生成页面组件");
        }
        
        log.info("复杂Vue项目生成测试通过！");
    }
}
