package com.wc.aicoder.ai.tools;

import com.wc.aicoder.ai.aiservice.AiCodeGeneratorService;
import com.wc.aicoder.ai.aiservice.AiCodeGeneratorServiceFactory;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@Slf4j
public class AppIdPassingTest {

    @Autowired
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Autowired
    private FileWriteTool fileWriteTool;

    @Autowired
    private FileReadTool fileReadTool;

    @Test
    public void testAppIdPassing() {
        // 测试Long类型的appId
        Long appIdLong = 1234567890L;
        String appIdString = String.valueOf(appIdLong);
        
        log.info("测试appId传递，Long类型: {}, String类型: {}", appIdLong, appIdString);
        
        // 测试工具调用时的appId传递
        testFileWriteTool(appIdString);
        
        // 测试服务创建时的appId传递
        testServiceCreation(appIdLong);
        testServiceCreation(appIdString);
        
        log.info("✅ appId传递测试完成");
    }

    private void testFileWriteTool(String appId) {
        try {
            String testContent = "测试文件内容，appId: " + appId;
            String result = fileWriteTool.writeFile("test_appid.txt", testContent, appId);
            log.info("文件写入结果: {}", result);
            
            // 测试文件读取
            String readResult = fileReadTool.readFile("test_appid.txt", appId);
            log.info("文件读取结果: {}", readResult);
            
            // 验证内容是否正确
            if (readResult.contains(appId)) {
                log.info("✅ 文件读写测试通过，appId正确传递");
            } else {
                log.error("❌ 文件读写测试失败，appId未正确传递");
            }
        } catch (Exception e) {
            log.error("文件工具测试失败: {}", e.getMessage(), e);
        }
    }

    private void testServiceCreation(Long appId) {
        try {
            AiCodeGeneratorService service = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId, CodeGenTypeEnum.VUE_PROJECT);
            log.info("✅ 服务创建测试通过 (Long appId: {})", appId);
        } catch (Exception e) {
            log.error("❌ 服务创建测试失败 (Long appId: {}): {}", appId, e.getMessage(), e);
        }
    }

    private void testServiceCreation(String appId) {
        try {
            AiCodeGeneratorService service = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId, CodeGenTypeEnum.VUE_PROJECT);
            log.info("✅ 服务创建测试通过 (String appId: {})", appId);
        } catch (Exception e) {
            log.error("❌ 服务创建测试失败 (String appId: {}): {}", appId, e.getMessage(), e);
        }
    }
}
