package com.wc.aicoder.ai;

import com.wc.aicoder.ai.aiservice.AiCodeGenTypeRoutingService;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class AiDecisionRoutingTest {

    @Autowired
    private AiCodeGenTypeRoutingService aiCodeGenTypeRoutingService;

    @Test
    void testDecisionRouting() {
        // 测试不同类型的用户指令
        String[] testPrompts = {
            "创建一个简单的个人简历页面",
            "创建一个包含多个页面的企业官网",
            "创建一个功能完整的电商网站，包含购物车、支付等功能"
        };

        for (String prompt : testPrompts) {
            System.out.println("\n====================================");
            System.out.println("用户指令: " + prompt);
            
            // AI决策路由 - 分析用户需求并选择代码生成类型
            System.out.println("AI决策路由分析:");
            CodeGenTypeEnum codeGenTypeEnum = aiCodeGenTypeRoutingService.routeCodeGenType(prompt);
            System.out.println("选择的代码生成类型: " + codeGenTypeEnum.getText() + " (" + codeGenTypeEnum.getValue() + ")");
        }

        System.out.println("\n=== 测试完成 ===");
    }
}
