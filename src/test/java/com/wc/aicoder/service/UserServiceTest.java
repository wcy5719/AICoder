package com.wc.aicoder.service;

import com.wc.aicoder.service.impl.UserServiceImpl;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceTest {

    private UserService userService = new UserServiceImpl();

    @Test
    void testEncryptPassword() {
        String password = "test123";
        String encrypted = userService.getEncryptPassword(password);
        assertNotNull(encrypted);
        assertNotEquals(password, encrypted);
        System.out.println("加密后的密码: " + encrypted);
    }

    @Test
    void testUserRegisterValidation() {
        // 测试空参数
        assertThrows(Exception.class, () -> {
            userService.userRegister("", "password123", "password123");
        });

        // 测试账号长度不足
        assertThrows(Exception.class, () -> {
            userService.userRegister("abc", "password123", "password123");
        });

        // 测试密码长度不足
        assertThrows(Exception.class, () -> {
            userService.userRegister("user123", "pass", "pass");
        });

        // 测试密码不一致
        assertThrows(Exception.class, () -> {
            userService.userRegister("user123", "password123", "different");
        });
    }

    @Test
    void testUserLoginValidation() {
        // 测试空参数
        assertThrows(Exception.class, () -> {
            userService.userLogin("", "", null);
        });

        // 测试账号长度不足
        assertThrows(Exception.class, () -> {
            userService.userLogin("abc", "password123", null);
        });

        // 测试密码长度不足
        assertThrows(Exception.class, () -> {
            userService.userLogin("user123", "pass", null);
        });
    }
}
