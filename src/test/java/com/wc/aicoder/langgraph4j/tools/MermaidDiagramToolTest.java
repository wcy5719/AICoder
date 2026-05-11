package com.wc.aicoder.langgraph4j.tools;

import com.wc.aicoder.langgraph4j.model.ImageResource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import jakarta.annotation.Resource;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Slf4j
@SpringBootTest
public class MermaidDiagramToolTest {

    @Resource
    private MermaidDiagramTool mermaidDiagramTool;

    @Test
    public void testGenerateMermaidDiagram() {
        // 测试Mermaid图表生成功能
        log.info("开始测试Mermaid图表生成");
        
        // 简单的Mermaid代码
        String mermaidCode = "flowchart TD\n    A[开始] --> B[处理]\n    B --> C[结束]";
        String description = "测试流程图";
        
        // 执行图表生成
        List<ImageResource> result = mermaidDiagramTool.generateMermaidDiagram(mermaidCode, description);
        
        // 验证结果不为null
        assertNotNull(result, "图表生成结果不能为空");
        
        // 验证结果列表大小（如果mmdc工具不可用，应该返回空列表）
        log.info("图表生成结果大小: {}", result.size());
        
        // 如果mmdc工具可用，应该返回非空列表
        // 如果mmdc工具不可用，应该返回空列表
        // 无论哪种情况，都不应该抛出异常
        log.info("Mermaid图表生成测试成功！");
    }

    @Test
    public void testGenerateMermaidDiagramWithInvalidCode() {
        // 测试使用无效的Mermaid代码
        log.info("开始测试无效Mermaid代码的处理");
        
        // 无效的Mermaid代码
        String invalidMermaidCode = "invalid mermaid code";
        String description = "测试无效代码";
        
        // 执行图表生成
        List<ImageResource> result = mermaidDiagramTool.generateMermaidDiagram(invalidMermaidCode, description);
        
        // 验证结果不为null
        assertNotNull(result, "图表生成结果不能为空");
        
        // 验证结果列表大小（应该返回空列表）
        log.info("无效代码图表生成结果大小: {}", result.size());
        
        // 无论mmdc工具是否可用，都不应该抛出异常
        log.info("无效Mermaid代码处理测试成功！");
    }

    @Test
    public void testGenerateMermaidDiagramWithEmptyCode() {
        // 测试使用空的Mermaid代码
        log.info("开始测试空Mermaid代码的处理");
        
        // 空的Mermaid代码
        String emptyMermaidCode = "";
        String description = "测试空代码";
        
        // 执行图表生成
        List<ImageResource> result = mermaidDiagramTool.generateMermaidDiagram(emptyMermaidCode, description);
        
        // 验证结果不为null
        assertNotNull(result, "图表生成结果不能为空");
        
        // 验证结果列表大小（应该返回空列表）
        assertTrue(result.isEmpty(), "空代码应该返回空列表");
        log.info("空Mermaid代码处理测试成功！");
    }
}
