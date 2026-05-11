package com.wc.aicoder.langgraph4j;

import com.wc.aicoder.constant.AppConstant;
import com.wc.aicoder.core.AiCodeGeneratorFacade;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import com.wc.aicoder.utils.SpringContextUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.util.Arrays;
import java.util.List;

@Slf4j
@SpringBootTest
public class VueProjectGenerationTest {

    @Test
    public void testVueProjectGeneration() {
        // 生成一个唯一的appId
        long appId = System.currentTimeMillis();
        log.info("测试Vue项目生成，appId: {}", appId);
        
        // 构建测试提示词
        String prompt = "一个简单的商品vue";
        
        // 获取AI代码生成服务
        AiCodeGeneratorFacade codeGeneratorFacade = SpringContextUtil.getBean(AiCodeGeneratorFacade.class);
        
        // 生成Vue项目
        log.info("开始生成Vue项目...");
        codeGeneratorFacade.generateAndSaveCode(prompt, CodeGenTypeEnum.VUE_PROJECT, appId);
        log.info("Vue项目生成完成");
        
        // 检查生成的目录
        String generatedCodeDir = String.format("%s/vue_project_%d", AppConstant.CODE_OUTPUT_ROOT_DIR, appId);
        File projectDir = new File(generatedCodeDir);
        
        if (!projectDir.exists() || !projectDir.isDirectory()) {
            log.error("项目目录不存在: {}", generatedCodeDir);
            return;
        }
        
        // 定义必须存在的8个文件
        List<String> requiredFiles = Arrays.asList(
            "package.json",
            "vite.config.js",
            "index.html",
            "src/main.js",
            "src/App.vue",
            "src/router/index.js",
            "src/pages/Home.vue",
            "src/pages/About.vue"
        );
        
        // 检查每个文件是否存在且不为空
        int missingCount = 0;
        int emptyCount = 0;
        
        for (String relativePath : requiredFiles) {
            File file = new File(projectDir, relativePath);
            if (!file.exists()) {
                log.warn("文件不存在: {}", relativePath);
                missingCount++;
            } else if (file.length() == 0) {
                log.warn("文件为空: {}", relativePath);
                emptyCount++;
            } else {
                log.info("文件存在且不为空: {}", relativePath);
            }
        }
        
        // 输出测试结果
        log.info("\n测试结果:");
        log.info("项目目录: {}", generatedCodeDir);
        log.info("缺失文件数: {}", missingCount);
        log.info("空文件数: {}", emptyCount);
        
        if (missingCount == 0 && emptyCount == 0) {
            log.info("测试通过！AI成功生成了完整的8个Vue项目文件");
        } else {
            log.warn("测试失败！AI未能生成完整的Vue项目文件");
        }
    }
}
