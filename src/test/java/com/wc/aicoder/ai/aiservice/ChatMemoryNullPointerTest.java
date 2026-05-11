package com.wc.aicoder.ai.aiservice;

import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import jakarta.annotation.Resource;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@Slf4j
@SpringBootTest
public class ChatMemoryNullPointerTest {

    @Resource
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Test
    public void testVueProjectServiceCreation() {
        // 测试创建VUE_PROJECT类型的服务，验证是否会出现ChatMemoryService空指针异常
        log.info("开始测试Vue项目服务创建");
        
        long appId = System.currentTimeMillis();
        AiCodeGeneratorService service = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId, CodeGenTypeEnum.VUE_PROJECT);
        
        assertNotNull(service, "Vue项目服务创建失败");
        log.info("Vue项目服务创建成功，appId: {}", appId);
    }

    @Test
    public void testHtmlServiceCreation() {
        // 测试创建HTML类型的服务，作为对比
        log.info("开始测试HTML服务创建");
        
        long appId = System.currentTimeMillis();
        AiCodeGeneratorService service = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId, CodeGenTypeEnum.HTML);
        
        assertNotNull(service, "HTML服务创建失败");
        log.info("HTML服务创建成功，appId: {}", appId);
    }
}
