package com.wc.aicoder.controller;

import com.wc.aicoder.constant.AppConstant;
import com.wc.aicoder.service.AppService;
import com.wc.aicoder.model.dto.app.AppAddRequest;
import com.wc.aicoder.model.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 部署控制器测试
 * 测试部署链接是否能够正常访问
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DeployControllerTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private AppService appService;

    @Test
    void testDeployedAppAccess() throws Exception {
        // 1. 创建一个测试应用
        AppAddRequest appAddRequest = new AppAddRequest();
        appAddRequest.setInitPrompt("测试应用");
        
        User loginUser = new User();
        loginUser.setId(1L);
        
        long appId = appService.createApp(appAddRequest, loginUser);
        
        // 2. 创建一个简单的HTML文件到部署目录
        String codeGenType = "multi_file";
        String deployDirName = codeGenType + "_" + appId;
        Path deployDirPath = Paths.get(AppConstant.CODE_DEPLOY_ROOT_DIR, deployDirName);
        
        // 创建部署目录
        Files.createDirectories(deployDirPath);
        
        // 创建index.html文件
        String htmlContent = "<!DOCTYPE html><html><head><title>Test App</title></head><body><h1>Test App</h1><p>This is a test app.</p></body></html>";
        Path indexHtmlPath = deployDirPath.resolve("index.html");
        Files.writeString(indexHtmlPath, htmlContent);
        
        // 3. 测试访问部署链接
        String deployUrl = "http://localhost:" + port + "/api/deploy/" + appId + "/";
        System.out.println("Testing deploy URL: " + deployUrl);
        
        ResponseEntity<String> response = restTemplate.getForEntity(deployUrl, String.class);
        
        // 验证响应状态码
        assertEquals(HttpStatus.OK, response.getStatusCode());
        
        // 验证响应内容
        String responseBody = response.getBody();
        assertTrue(responseBody.contains("Test App"), "Response body should contain 'Test App'");
        assertTrue(responseBody.contains("This is a test app"), "Response body should contain 'This is a test app'");
        
        System.out.println("Deploy URL test successful!");
        System.out.println("Response status: " + response.getStatusCode());
        System.out.println("Response body: " + responseBody);
    }
}
