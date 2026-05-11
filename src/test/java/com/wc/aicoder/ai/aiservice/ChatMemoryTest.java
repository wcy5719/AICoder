package com.wc.aicoder.ai.aiservice;

import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@Slf4j
@SpringBootTest
public class ChatMemoryTest {

    @Autowired
    private ChatMemoryStore chatMemoryStore;

    @Autowired
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Test
    public void testChatMemoryStoreInjection() {
        log.info("测试ChatMemoryStore注入");
        assertNotNull(chatMemoryStore, "ChatMemoryStore注入失败");
        log.info("ChatMemoryStore注入成功: {}", chatMemoryStore.getClass().getName());
    }

    @Test
    public void testMessageWindowChatMemoryCreation() {
        log.info("测试MessageWindowChatMemory创建");
        long appId = 12345;
        
        MessageWindowChatMemory messageWindowChatMemory = MessageWindowChatMemory.builder()
                .id(appId)
                .chatMemoryStore(chatMemoryStore)
                .maxMessages(20)
                .build();
        
        assertNotNull(messageWindowChatMemory, "MessageWindowChatMemory创建失败");
        log.info("MessageWindowChatMemory创建成功: {}", messageWindowChatMemory);
    }

    @Test
    public void testAiCodeGeneratorServiceCreation() {
        log.info("测试AiCodeGeneratorService创建");
        long appId = 12345;
        
        AiCodeGeneratorService service = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId, CodeGenTypeEnum.HTML);
        
        assertNotNull(service, "AiCodeGeneratorService创建失败");
        log.info("AiCodeGeneratorService创建成功: {}", service);
    }

    @Test
    public void testChatMemoryServiceIntegration() {
        log.info("测试ChatMemoryService集成");
        long appId = 12345;
        
        // 创建服务实例
        AiCodeGeneratorService service = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId, CodeGenTypeEnum.HTML);
        assertNotNull(service, "AiCodeGeneratorService创建失败");
        
        log.info("ChatMemoryService集成测试成功");
    }
}
