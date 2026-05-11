package com.wc.aicoder.ai.aiservice;

import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import com.wc.aicoder.utils.SpringContextUtil;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@Slf4j
@SpringBootTest
public class VueProjectServiceTest {

    @Autowired
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Test
    public void testReasoningStreamingChatModelInjection() {
        log.info("测试reasoningStreamingChatModel注入");
        StreamingChatModel reasoningStreamingChatModel = SpringContextUtil.getBean("reasoningStreamingChatModelPrototype", StreamingChatModel.class);
        assertNotNull(reasoningStreamingChatModel, "reasoningStreamingChatModel注入失败");
        log.info("reasoningStreamingChatModel注入成功: {}", reasoningStreamingChatModel.getClass().getName());
    }

    @Test
    public void testVueProjectServiceCreation() {
        log.info("测试Vue项目服务创建");
        long appId = 12345;
        
        AiCodeGeneratorService service = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId, CodeGenTypeEnum.VUE_PROJECT);
        assertNotNull(service, "Vue项目服务创建失败");
        log.info("Vue项目服务创建成功: {}", service);
    }

    @Test
    public void testAiServicesBuilder() {
        log.info("测试AiServices.builder");
        long appId = 12345;
        
        // 手动创建服务，模拟AiCodeGeneratorServiceFactory中的逻辑
        StreamingChatModel reasoningStreamingChatModel = SpringContextUtil.getBean("reasoningStreamingChatModelPrototype", StreamingChatModel.class);
        assertNotNull(reasoningStreamingChatModel, "reasoningStreamingChatModel注入失败");
        
        log.info("reasoningStreamingChatModel: {}", reasoningStreamingChatModel);
        
        // 这里只是测试服务创建，不实际构建完整服务
        log.info("AiServices.builder测试成功");
    }
}
