package com.wc.aicoder.langgraph4j;

import com.wc.aicoder.langgraph4j.node.CodeQualityCheckNode;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@Slf4j
public class CodeQualityCheckReadTest {

    @Test
    public void testReadVueProject() {
        // 使用现有的vue项目目录进行测试
        String vueProjectDir = "/Users/WangChenYang/IdeaProjects/实战项目/AiCoder/tmp/code_output/vue_project_1774928154803";
        
        log.info("开始测试质量检查节点读取Vue项目: {}", vueProjectDir);
        
        // 调用CodeQualityCheckNode的读取方法
        String codeContent = CodeQualityCheckNode.readAndConcatenateCodeFiles(vueProjectDir);
        
        log.info("读取完成，代码内容长度: {}", codeContent.length());
        
        // 输出前1000个字符，查看读取结果
        if (codeContent.length() > 1000) {
            log.info("代码内容预览:\n{}", codeContent.substring(0, 1000) + "...");
        } else {
            log.info("代码内容:\n{}", codeContent);
        }
        
        // 验证是否成功读取到文件
        if (codeContent.length() > 0) {
            log.info("✅ 测试通过：成功读取到Vue项目文件");
        } else {
            log.error("❌ 测试失败：未能读取到Vue项目文件");
        }
    }

    @Test
    public void testReadNonExistentDir() {
        // 测试不存在的目录
        String nonExistentDir = "/Users/WangChenYang/IdeaProjects/实战项目/AiCoder/tmp/code_output/non_existent_dir";
        
        log.info("开始测试读取不存在的目录: {}", nonExistentDir);
        
        // 调用CodeQualityCheckNode的读取方法
        String codeContent = CodeQualityCheckNode.readAndConcatenateCodeFiles(nonExistentDir);
        
        log.info("读取完成，代码内容长度: {}", codeContent.length());
        
        // 验证是否返回空字符串
        if (codeContent.length() == 0) {
            log.info("✅ 测试通过：正确处理不存在的目录");
        } else {
            log.error("❌ 测试失败：未能正确处理不存在的目录");
        }
    }
}
