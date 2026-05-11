import com.wc.aicoder.core.VueProjectCodeGenerator;
import com.wc.aicoder.langgraph4j.node.PromptEnhancerNode;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

import java.io.File;
import java.util.Set;

public class TestVueProjectGeneration {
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
            java.util.Map<String, Object> stateMap = WorkflowContext.saveContext(workflowContext);
            org.bsc.langgraph4j.prebuilt.MessagesState<String> messagesState = new org.bsc.langgraph4j.prebuilt.MessagesState<>(java.util.List.of(), stateMap);
            PromptEnhancerNode.create().execute(messagesState);
            // 更新workflowContext
            workflowContext = WorkflowContext.getContext(messagesState);
            
            // 构建生成目录路径
            String generatedCodeDir = "tmp/code_output/vue_project_test";
            File dir = new File(generatedCodeDir);
            if (dir.exists()) {
                // 清空目录
                deleteDirectory(dir);
            }
            dir.mkdirs();
            
            // 执行代码生成（代码生成AI）
            System.out.println("=== 执行代码生成（代码生成AI）===");
            VueProjectCodeGenerator vueGenerator = context.getBean(VueProjectCodeGenerator.class);
            Set<String> generatedFiles = vueGenerator.generateVueProject(
                "12345",
                "", // 使用空字符串，因为系统提示词已经包含了所有信息
                generatedCodeDir,
                userInput
            );
            
            // 验证项目完整性
            System.out.println("=== 验证项目完整性 ===");
            boolean isComplete = vueGenerator.validateProject(generatedCodeDir);
            
            // 输出结果
            System.out.println("\n=== 测试结果 ===");
            System.out.println("用户输入: " + userInput);
            System.out.println("增强后的提示词: " + workflowContext.getEnhancedPrompt().substring(0, Math.min(200, workflowContext.getEnhancedPrompt().length())) + "...");
            System.out.println("生成的文件: " + generatedFiles);
            System.out.println("项目是否完整: " + isComplete);
            System.out.println("生成目录: " + generatedCodeDir);
            
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            // 关闭上下文
            ((ClassPathXmlApplicationContext) context).close();
        }
    }
    
    private static void deleteDirectory(File directory) {
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteDirectory(file);
                } else {
                    file.delete();
                }
            }
        }
        directory.delete();
    }
}