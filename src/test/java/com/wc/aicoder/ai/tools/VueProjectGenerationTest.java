package com.wc.aicoder.ai.tools;

import com.wc.aicoder.ai.aiservice.AiCodeGeneratorService;
import com.wc.aicoder.ai.aiservice.AiCodeGeneratorServiceFactory;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.beans.factory.annotation.Autowired;
import cn.hutool.core.io.FileUtil;
import java.io.File;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Slf4j
public class VueProjectGenerationTest {

    @Autowired
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Test
    public void testVueProjectGeneration() throws InterruptedException {
        // 测试用的appId
        String testAppId = "8888888888";
        
        // 获取AI服务实例
        AiCodeGeneratorService service = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(testAppId, CodeGenTypeEnum.VUE_PROJECT);
        
        // 构造指令，让AI生成Vue项目
        String prompt = "创建一个简单的Vue项目，包含首页和关于页面";
        
        CountDownLatch latch = new CountDownLatch(1);
        
        // 执行代码生成
        service.generateVueProjectCodeStream(testAppId, prompt)
                .doOnComplete(() -> {
                    log.info("Vue项目生成完成");
                    latch.countDown();
                })
                .doOnError(error -> {
                    log.error("Vue项目生成失败: {}", error.getMessage());
                    latch.countDown();
                })
                .subscribe(
                        chunk -> log.info("收到AI响应: {}", chunk),
                        error -> log.error("订阅错误: {}", error.getMessage()),
                        () -> log.info("订阅完成")
                );
        
        // 等待AI生成完成，最多等待3分钟
        boolean completed = latch.await(3, TimeUnit.MINUTES);
        assertTrue(completed, "Vue项目生成超时");
        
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
        File viteConfig = new File(vueProjectDir, "vite.config.js");
        File srcDir = new File(vueProjectDir, "src");
        
        assertTrue(packageJson.exists(), "package.json文件不存在");
        assertTrue(indexHtml.exists(), "index.html文件不存在");
        assertTrue(viteConfig.exists(), "vite.config.js文件不存在");
        assertTrue(srcDir.exists() && srcDir.isDirectory(), "src目录不存在");
        
        // 验证src目录下的文件
        File[] srcFiles = srcDir.listFiles();
        assertNotNull(srcFiles, "src目录列表获取失败");
        assertTrue(srcFiles.length > 0, "src目录为空");
        
        // 验证main.js、App.vue和router目录
        File mainJs = new File(srcDir, "main.js");
        File appVue = new File(srcDir, "App.vue");
        File routerDir = new File(srcDir, "router");
        
        assertTrue(mainJs.exists(), "main.js文件不存在");
        assertTrue(appVue.exists(), "App.vue文件不存在");
        assertTrue(routerDir.exists() && routerDir.isDirectory(), "router目录不存在");
        
        // 验证router目录下的文件
        File[] routerFiles = routerDir.listFiles();
        assertNotNull(routerFiles, "router目录列表获取失败");
        assertTrue(routerFiles.length > 0, "router目录为空");
        
        File routerIndex = new File(routerDir, "index.js");
        assertTrue(routerIndex.exists(), "router/index.js文件不存在");
        
        // 验证pages目录
        File pagesDir = new File(srcDir, "pages");
        assertTrue(pagesDir.exists() && pagesDir.isDirectory(), "pages目录不存在");
        
        // 验证pages目录下的文件
        File[] pagesFiles = pagesDir.listFiles();
        assertNotNull(pagesFiles, "pages目录列表获取失败");
        assertTrue(pagesFiles.length > 0, "pages目录为空");
        
        File homeVue = new File(pagesDir, "Home.vue");
        File aboutVue = new File(pagesDir, "About.vue");
        
        assertTrue(homeVue.exists(), "pages/Home.vue文件不存在");
        assertTrue(aboutVue.exists(), "pages/About.vue文件不存在");
        
        log.info("Vue项目生成成功，目录包含 {} 个文件/目录", files.length);
        for (File file : files) {
            log.info("  - {}", file.getName());
        }
        
        log.info("✅ Vue项目生成测试通过，所有文件都已生成");
    }
}
