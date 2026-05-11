package com.wc.aicoder;

import com.wc.aicoder.service.UserService;
import com.wc.aicoder.service.AppService;
import com.wc.aicoder.model.dto.app.AppDeployRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import com.wc.aicoder.model.entity.User;

@SpringBootTest
@AutoConfigureMockMvc
public class SessionTest {

    @Autowired
    private UserService userService;

    @Autowired
    private AppService appService;

    @Test
    public void testSessionManagement() {
        // 创建模拟的HTTP请求和会话
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);

        try {
            // 尝试获取登录用户（应该失败，因为还未登录）
            System.out.println("尝试获取登录用户（未登录状态）...");
            userService.getLoginUser(request);
        } catch (Exception e) {
            System.out.println("预期的未登录错误: " + e.getMessage());
        }

        // 注册测试用户
        System.out.println("\n注册测试用户...");
        try {
            long userId = userService.userRegister("test", "12345678", "12345678");
            System.out.println("注册成功！用户ID: " + userId);
        } catch (Exception e) {
            System.out.println("注册过程中出现错误: " + e.getMessage());
            // 忽略注册错误，因为用户可能已经存在
        }

        // 模拟用户登录
        System.out.println("\n模拟用户登录...");
        try {
            // 使用用户名"test"和密码"12345678"登录
            userService.userLogin("test", "12345678", request);
            System.out.println("登录成功！");

            // 再次尝试获取登录用户（应该成功）
            System.out.println("\n尝试获取登录用户（已登录状态）...");
            User loginUser = userService.getLoginUser(request);
            System.out.println("获取登录用户成功: " + loginUser);

            // 模拟部署应用
            System.out.println("\n模拟部署应用...");
            AppDeployRequest deployRequest = new AppDeployRequest();
            deployRequest.setAppId(1L); // 假设应用ID为1
            String deployUrl = appService.deployApp(1L, loginUser);
            System.out.println("部署成功！部署URL: " + deployUrl);

        } catch (Exception e) {
            System.out.println("测试过程中出现错误: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
