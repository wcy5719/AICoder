package com.wc.aicoder.ai;

import cn.hutool.core.util.StrUtil;
import com.wc.aicoder.constant.AppConstant;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 代码质量检查专项测试
 * 单独测试质量检查节点功能
 */
@Slf4j
@SpringBootTest
public class CodeQualityCheckOnlyTest {

    /**
     * 测试代码质量检查功能
     * 使用之前生成的Vue项目目录
     */
    @Test
    public void testCodeQualityCheck() {
        log.info("=== 开始代码质量检查测试 ===");

        // 使用之前测试生成的目录
        String testAppId = "7777777777";
        String projectDir = String.format("%s/vue_project_%s", AppConstant.CODE_OUTPUT_ROOT_DIR, testAppId);

        log.info("测试项目目录：{}", projectDir);

        // 检查目录是否存在
        java.io.File dir = new java.io.File(projectDir);
        if (!dir.exists() || !dir.isDirectory()) {
            log.error("项目目录不存在：{}", projectDir);
            throw new RuntimeException("项目目录不存在");
        }

        try {
            // 执行质量检查
            log.info("开始执行代码质量检查...");
            // 首先读取代码文件内容
            String codeContent = com.wc.aicoder.langgraph4j.node.CodeQualityCheckNode.readAndConcatenateCodeFiles(projectDir);
            
            if (StrUtil.isBlank(codeContent)) {
                log.warn("未找到可检查的代码文件");
            } else {
                log.info("成功读取到代码文件内容，开始质量检查");
                // 调用质量检查服务
                com.wc.aicoder.langgraph4j.ai.CodeQualityCheckService qualityCheckService = 
                    com.wc.aicoder.utils.SpringContextUtil.getBean(com.wc.aicoder.langgraph4j.ai.CodeQualityCheckService.class);
                com.wc.aicoder.langgraph4j.model.QualityResult qualityResult = qualityCheckService.check(codeContent);
                
                log.info("=== 代码质量检查完成 ===");
                log.info("质量检查结果：");
                log.info("  是否通过：{}", qualityResult.getIsValid());
                log.info("  错误数量：{}", 
                    qualityResult.getErrors() != null ? qualityResult.getErrors().size() : 0);
                if (qualityResult.getErrors() != null) {
                    qualityResult.getErrors().forEach(error -> 
                        log.info("    错误：{}", error));
                }
                log.info("  建议数量：{}", 
                    qualityResult.getSuggestions() != null ? qualityResult.getSuggestions().size() : 0);
                if (qualityResult.getSuggestions() != null) {
                    qualityResult.getSuggestions().forEach(suggestion -> 
                        log.info("    建议：{}", suggestion));
                }
            }

        } catch (Exception e) {
            log.error("代码质量检查测试失败", e);
            throw new RuntimeException(e);
        }
    }
}
