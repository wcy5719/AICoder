import com.wc.aicoder.ai.aiservice.AiCodeGeneratorServiceFactory;
import com.wc.aicoder.ai.aiservice.AiCodeGeneratorService;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

public class TestThemeAnalysis {
    public static void main(String[] args) {
        // 加载Spring上下文
        ApplicationContext context = new ClassPathXmlApplicationContext("applicationContext.xml");
        
        // 获取AI服务工厂
        AiCodeGeneratorServiceFactory factory = context.getBean(AiCodeGeneratorServiceFactory.class);
        
        // 创建用于主题分析的AI服务实例
        AiCodeGeneratorService aiService = factory.createAiCodeGeneratorService("theme_analysis", CodeGenTypeEnum.HTML);
        
        // 测试主题分析
        String originalPrompt = "一个简单的商品vue";
        String analysisPrompt = String.format(
            "请分析以下用户输入的项目描述，提取项目主题和类型，并生成相应的主题定制要求。\n\n" +
            "用户输入：%s\n\n" +
            "请按以下格式输出（如果无法确定主题，请输出\"无\")：\n\n" +
            "## 项目主题要求\n" +
            "这是一个[主题类型]项目，请根据这个主题定制整个项目的内容、布局和功能。\n" +
            "具体要求：\n" +
            "1. 页面标题和导航必须与[主题]相关\n" +
            "2. 页面内容必须展示[主题]相关的信息和功能\n" +
            "3. 样式设计必须符合[主题]的风格和氛围\n" +
            "4. 添加与[主题]相关的交互功能和组件\n\n" +
            "示例输出：\n" +
            "## 项目主题要求\n" +
            "这是一个学习/教育项目，请根据这个主题定制整个项目的内容、布局和功能。\n" +
            "具体要求：\n" +
            "1. 页面标题和导航必须与学习/教育相关\n" +
            "2. 页面内容必须展示学习/教育相关的信息和功能\n" +
            "3. 样式设计必须符合学习/教育的风格和氛围\n" +
            "4. 添加与学习/教育相关的交互功能和组件",
            originalPrompt
        );
        
        // 调用AI进行分析
        System.out.println("正在分析主题...");
        String result = aiService.generateCode("theme_analysis", analysisPrompt);
        
        // 输出结果
        System.out.println("原始提示词: " + originalPrompt);
        System.out.println("分析结果: ");
        System.out.println(result);
        
        // 关闭上下文
        ((ClassPathXmlApplicationContext) context).close();
    }
}