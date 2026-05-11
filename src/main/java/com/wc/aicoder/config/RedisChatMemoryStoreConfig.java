package com.wc.aicoder.config;

import dev.langchain4j.community.store.memory.chat.redis.RedisChatMemoryStore;
import dev.langchain4j.store.memory.chat.InMemoryChatMemoryStore;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/*
    redis的一个持久化对话记忆的配置类
 */
@Slf4j
@Configuration
public class RedisChatMemoryStoreConfig {

    @Value("${spring.data.redis.host:localhost}")
    private String host;

    @Value("${spring.data.redis.port:6379}")
    private int port;

    @Value("${spring.data.redis.ttl:3600}")
    private long ttl;

    @Value("${spring.data.redis.password:}")
    private String password;

    @Bean
    @Profile("!test")
    public ChatMemoryStore chatMemoryStore(){
        log.info("创建InMemoryChatMemoryStore实例（不使用RedisJSON）");
        InMemoryChatMemoryStore store = new InMemoryChatMemoryStore();
        log.info("InMemoryChatMemoryStore实例创建成功: {}", store);
        return store;
    }

    @Bean
    @Profile("test")
    public ChatMemoryStore inMemoryChatMemoryStore(){
        log.info("创建InMemoryChatMemoryStore实例");
        InMemoryChatMemoryStore store = new InMemoryChatMemoryStore();
        log.info("InMemoryChatMemoryStore实例创建成功: {}", store);
        return store;
    }

}
