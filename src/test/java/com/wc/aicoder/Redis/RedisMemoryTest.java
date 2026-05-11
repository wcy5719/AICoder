package com.wc.aicoder.Redis;

import dev.langchain4j.community.store.memory.chat.redis.RedisChatMemoryStore;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;

@SpringBootTest
public class RedisMemoryTest {

    @Resource
    private RedisChatMemoryStore redisChatMemoryStore;

    @Test
    void hello(){

        System.out.println(redisChatMemoryStore.getClass().getName());
    }
}
