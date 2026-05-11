package com.wc.aicoder.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
@Slf4j
public class DatabaseInitConfig {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Bean
    public ApplicationRunner databaseInit() {
        return args -> {
            try {
                // 直接执行建表语句，避免解析错误
                // 创建用户表
                String createUserTable = "CREATE TABLE IF NOT EXISTS `user` (" +
                        "id BIGINT PRIMARY KEY," +
                        "userAccount VARCHAR(256) NOT NULL," +
                        "userPassword VARCHAR(512) NOT NULL," +
                        "userName VARCHAR(256)," +
                        "userAvatar VARCHAR(1024)," +
                        "userProfile VARCHAR(512)," +
                        "userRole VARCHAR(256) DEFAULT 'user' NOT NULL," +
                        "editTime TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL," +
                        "createTime TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL," +
                        "updateTime TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL," +
                        "isDelete TINYINT DEFAULT 0 NOT NULL," +
                        "UNIQUE (userAccount)" +
                        ")";
                jdbcTemplate.execute(createUserTable);
                log.info("创建用户表成功");

                // 创建应用表
                String createAppTable = "CREATE TABLE IF NOT EXISTS `app` (" +
                        "id BIGINT PRIMARY KEY," +
                        "appName VARCHAR(256)," +
                        "cover VARCHAR(512)," +
                        "initPrompt TEXT," +
                        "codeGenType VARCHAR(64)," +
                        "deployKey VARCHAR(64)," +
                        "deployedTime TIMESTAMP," +
                        "priority INT DEFAULT 0 NOT NULL," +
                        "userId BIGINT NOT NULL," +
                        "editTime TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL," +
                        "createTime TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL," +
                        "updateTime TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL," +
                        "isDelete TINYINT DEFAULT 0 NOT NULL," +
                        "UNIQUE (deployKey)" +
                        ")";
                jdbcTemplate.execute(createAppTable);
                log.info("创建应用表成功");

                // 检查并添加缺失的codeGenType列
                try {
                    String addCodeGenTypeColumn = "ALTER TABLE `app` ADD COLUMN IF NOT EXISTS `codeGenType` VARCHAR(64)";
                    jdbcTemplate.execute(addCodeGenTypeColumn);
                } catch (Exception e) {
                    log.warn("添加codeGenType列失败，可能已存在: {}", e.getMessage());
                }

                // 检查并添加缺失的initPrompt列
                try {
                    String addInitPromptColumn = "ALTER TABLE `app` ADD COLUMN IF NOT EXISTS `initPrompt` TEXT";
                    jdbcTemplate.execute(addInitPromptColumn);
                } catch (Exception e) {
                    log.warn("添加initPrompt列失败，可能已存在: {}", e.getMessage());
                }

                // 创建对话历史表
                String createChatHistoryTable = "CREATE TABLE IF NOT EXISTS `chat_history` (" +
                        "id BIGINT PRIMARY KEY," +
                        "message TEXT NOT NULL," +
                        "messageType VARCHAR(32) NOT NULL," +
                        "appId BIGINT NOT NULL," +
                        "userId BIGINT NOT NULL," +
                        "createTime TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL," +
                        "updateTime TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL," +
                        "isDelete TINYINT DEFAULT 0 NOT NULL" +
                        ")";
                jdbcTemplate.execute(createChatHistoryTable);
                log.info("创建对话历史表成功");

                log.info("数据库初始化完成");
            } catch (Exception e) {
                log.error("数据库初始化失败", e);
            }
        };
    }
}
