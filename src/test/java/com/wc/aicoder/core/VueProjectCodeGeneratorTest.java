package com.wc.aicoder.core;

import com.wc.aicoder.constant.AppConstant;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;

@Slf4j
@SpringBootTest
public class VueProjectCodeGeneratorTest {

    @Autowired
    private VueProjectCodeGenerator vueProjectCodeGenerator;

    @Test
    public void testGenerateVueProject() throws Exception {
        log.info("开始测试生成Vue项目");

        // 生成唯一的appId
        String appId = String.valueOf(System.currentTimeMillis());
        log.info("使用appId: {}", appId);

        // 构建用户提示词
        String userPrompt = "一个简单的商品vue";
        log.info("用户提示词: {}", userPrompt);

        // 创建项目目录
        String projectDir = AppConstant.CODE_OUTPUT_ROOT_DIR + "/vue_project_" + appId;
        File dir = new File(projectDir);
        if (!dir.exists()) {
            boolean created = dir.mkdirs();
            log.info("创建项目目录: {}, 结果: {}", projectDir, created);
        }

        // 使用VueProjectCodeGenerator生成代码
        log.info("开始调用VueProjectCodeGenerator生成代码...");
        long startTime = System.currentTimeMillis();
        Set<String> generatedFiles = vueProjectCodeGenerator.generateVueProject(appId, userPrompt, projectDir, userPrompt);
        long endTime = System.currentTimeMillis();
        log.info("AI生成完成，耗时: {} ms", endTime - startTime);
        log.info("生成的文件: {}", generatedFiles);

        // 检查生成的文件
        Set<String> expectedFiles = new HashSet<>();
        expectedFiles.add("package.json");
        expectedFiles.add("vite.config.js");
        expectedFiles.add("index.html");
        expectedFiles.add("src/main.js");
        expectedFiles.add("src/App.vue");
        expectedFiles.add("src/router/index.js");
        expectedFiles.add("src/pages/Home.vue");
        expectedFiles.add("src/pages/About.vue");

        log.info("生成结果: 期望={}, 实际生成={}", expectedFiles.size(), generatedFiles.size());

        // 检查生成的代码是否包含商品相关的功能
        if (generatedFiles.contains("src/pages/Home.vue")) {
            File homeFile = new File(projectDir, "src/pages/Home.vue");
            String homeContent = Files.readString(Paths.get(homeFile.getAbsolutePath()));
            log.info("Home.vue内容长度: {} 字符", homeContent.length());
            log.info("Home.vue内容: {}", homeContent.length() > 500 ? homeContent.substring(0, 500) + "..." : homeContent);

            // 检查是否包含商品相关的关键词
            boolean hasProductKeywords = homeContent.contains("商品") || homeContent.contains("product") || homeContent.contains("商品列表") || homeContent.contains("product list");
            log.info("是否包含商品相关关键词: {}", hasProductKeywords);
        }
    }


}
