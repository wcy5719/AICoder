import com.wc.aicoder.langgraph4j.node.PromptEnhancerNode;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

import java.util.Map;

public class TestPromptEnhancer {
    public static void main(String[] args) {
        // 加载Spring上下文
        ApplicationContext context = new ClassPathXmlApplicationContext("applicationContext.xml");
        
        try {
            // 测试商品相关的用户输入
            String userInput = "一个商品展示网站，需要包含商品列表、商品详情和购物车功能";
            
            // 构建工作流上下文
            WorkflowContext workflowContext = new WorkflowContext();
            workflowContext.setAppId(12345L);
            workflowContext.setCodeGenType(CodeGenTypeEnum.VUE_PROJECT);
            workflowContext.setOriginalPrompt(userInput);
            
            // 执行提示词增强（路由AI）
            System.out.println("=== 执行提示词增强（路由AI）===");
            // 使用Map创建MessagesState
            Map<String, Object> stateMap = WorkflowContext.saveContext(workflowContext);
            // 创建MessagesState实例
            org.bsc.langgraph4j.prebuilt.MessagesState<String> messagesState = new org.bsc.langgraph4j.prebuilt.MessagesState<>();
            messagesState.data().put(WorkflowContext.WORKFLOW_CONTEXT, workflowContext);
            // 执行PromptEnhancerNode
            var result = PromptEnhancerNode.create().execute(messagesState).block();
            // 更新workflowContext
            workflowContext = WorkflowContext.getContext(result);
            
            // 输出结果
            System.out.println("\n=== 提示词增强结果 ===");
            System.out.println("用户输入: " + userInput);
            System.out.println("增强后的提示词: " + workflowContext.getEnhancedPrompt().substring(0, Math.min(200, workflowContext.getEnhancedPrompt().length())) + "...");
            System.out.println("提示词增强完成！");
            
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            // 关闭上下文
            ((ClassPathXmlApplicationContext) context).close();
        }
    }
}