package com.wc.aicoder.local;

import com.wc.aicoder.core.VueProjectCodeGenerator;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import jakarta.annotation.Resource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 本地手动测试：专门验证 Vue 项目生成链路。
 * 依赖本地 AI/MinIO 等环境，默认禁用，按需手动启用执行。
 */
@Slf4j
@SpringBootTest
class VueProjectGenerationLocalTest {

    @Resource
    private VueProjectCodeGenerator vueProjectCodeGenerator;

    @Test
    void shouldGenerateCompleteVueProject() throws Exception {
        String appId = String.valueOf(System.currentTimeMillis());
        String userPrompt = "创建一个简单的商品展示Vue项目，包含首页和关于页";
        String projectDir = System.getProperty("user.dir") + "/tmp/code_output/vue_project_" + appId;

        cleanDirectory(projectDir);
        log.info("开始本地Vue生成测试, appId={}, dir={}", appId, projectDir);

        Set<String> generatedFiles = vueProjectCodeGenerator.generateVueProject(appId, userPrompt, projectDir, userPrompt);
        boolean isComplete = vueProjectCodeGenerator.validateProject(projectDir);

        log.info("本地Vue生成测试结束, generatedFiles={}, isComplete={}", generatedFiles.size(), isComplete);
        assertFalse(generatedFiles.isEmpty(), "AI未生成任何文件");
        assertTrue(isComplete, "Vue项目关键文件不完整");

        String semantic = Files.readString(Paths.get(projectDir, "src/pages/Home.vue"))
                + Files.readString(Paths.get(projectDir, "src/pages/About.vue"))
                + Files.readString(Paths.get(projectDir, "src/App.vue"));
        assertNotNull(semantic);
        String lower = semantic.toLowerCase();
        boolean semanticMatched = lower.contains("商品")
                || lower.contains("product")
                || lower.contains("price")
                || lower.contains("购物车")
                || lower.contains("cart");
        assertTrue(semanticMatched, "生成结果缺少商品业务语义，仍是模板化输出");
    }

    private void cleanDirectory(String projectDir) throws IOException {
        Path path = Paths.get(projectDir);
        if (!Files.exists(path)) {
            return;
        }
        Files.walk(path)
                .sorted(Comparator.reverseOrder())
                .forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException e) {
                        throw new RuntimeException("清理目录失败: " + p, e);
                    }
                });
    }
}
