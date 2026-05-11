package com.wc.aicoder.langgraph4j.node;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.wc.aicoder.langgraph4j.model.ImageResource;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import com.wc.aicoder.utils.SpringContextUtil;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import reactor.core.publisher.Flux;

import java.util.List;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;//需要导入一个静态方法

@Slf4j
public class PromptEnhancerNode { //一个节点代码块：Prompt增强节点

    public static AsyncNodeAction<MessagesState<String>> create() {

        return node_async(state -> {

            WorkflowContext context = WorkflowContext.getContext(state);//先获取到工作流数据：flow上下文
            log.info("执行节点：提示词增强");

            //从这个上下文中获取这个节点所需要的信息
            String originalPrompt = context.getOriginalPrompt();
            String imageListStr = context.getImageListStr();
            List<ImageResource> imageList = context.getImageList();

            //获取到原料，准备开始提示词增强了
            StringBuilder enhancedPromptBuilder = new StringBuilder();//创建一个builder
            
            // 添加用户原始提示词
            enhancedPromptBuilder.append("## 用户需求\n");
            enhancedPromptBuilder.append(originalPrompt);//先添加原始的提示词

            // 简单提示词不做主题扩写，避免把简单业务需求“过度增强”为混合指令。
            if (!isSimplePrompt(originalPrompt)) {
                String themeRequirements = generateThemeRequirements(originalPrompt);
                if (StrUtil.isNotBlank(themeRequirements)) {
                    enhancedPromptBuilder.append("\n\n").append(themeRequirements);
                }
            } else {
                log.info("检测到简单提示词，跳过主题扩写，保持用户需求纯净");
            }

            if (CollUtil.isNotEmpty(imageList) || StrUtil.isNotBlank(imageListStr)) { //判断上一个节点有没有正常工作，是否得到了相关图片

                enhancedPromptBuilder.append("\n\n## 可用素材资源 \n");
                enhancedPromptBuilder.append("请在生成的网站使用以下图片资源，将这些图片合理地嵌入到网站的相关位置");
                if (CollUtil.isNotEmpty(imageList)) {
                    for (ImageResource image : imageList) {

                        enhancedPromptBuilder.append("- ")
                                .append(image.getImageCategory().getText())
                                .append(": ")
                                .append(image.getDescription())
                                .append("(")
                                .append(image.getUrl())
                                .append(")\n");
                    }
                } else {
                    enhancedPromptBuilder.append(imageListStr);
                }
            }


                String enhancedPrompt = enhancedPromptBuilder.toString();//构建完成以后返回增强的提示词
                context.setCurrentStep("提示词增强");
                context.setEnhancedPrompt(enhancedPrompt);
                log.info("提示词增强完成：增强后的:{}字符", enhancedPrompt.length());
                log.info("增强后的提示词内容: {}", enhancedPrompt.substring(0, Math.min(1000, enhancedPrompt.length())) + (enhancedPrompt.length() > 1000 ? "..." : ""));
                
                return WorkflowContext.saveContext(context);

        });
    }

    private static boolean isSimplePrompt(String prompt) {
        if (StrUtil.isBlank(prompt)) {
            return true;
        }
        String content = prompt.trim();
        // 简单场景：字数较短且无复杂结构标记（列表/代码块/多段需求）
        return content.length() <= 80
                && !content.contains("```")
                && !content.contains("\n-")
                && !content.contains("\n1.")
                && !content.contains("并且")
                && !content.contains("同时");
    }

    /**
     * 使用AI分析用户提示词，生成主题定制要求
     * @param originalPrompt 用户原始提示词
     * @return 主题定制要求
     */
    private static String generateThemeRequirements(String originalPrompt) {
        if (StrUtil.isBlank(originalPrompt)) {
            return null;
        }

        try {
            // 构建AI分析提示词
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

            log.info("开始分析主题，原始提示词: {}", originalPrompt);
            log.info("分析提示词: {}", analysisPrompt);

            // 直接创建一个新的AI服务实例，确保使用新的系统提示词文件
            com.wc.aicoder.ai.aiservice.AiCodeGeneratorServiceFactory factory = SpringContextUtil.getBean(com.wc.aicoder.ai.aiservice.AiCodeGeneratorServiceFactory.class);
            com.wc.aicoder.ai.aiservice.AiCodeGeneratorService aiService = factory.createAiCodeGeneratorService("theme_analysis", com.wc.aicoder.model.enums.CodeGenTypeEnum.HTML);
            
            // 调用AI进行分析
            log.info("调用AI进行主题分析...");
            String result = aiService.generateCode("theme_analysis", analysisPrompt);
            log.info("主题分析结果: {}", result);
            
            // 如果AI返回"无"或空，则不添加主题要求
            if (StrUtil.isBlank(result) || result.trim().equals("无")) {
                log.info("主题分析结果为'无'，不添加主题要求");
                return null;
            }
            
            // 提取纯文本格式的主题定制要求
            String themeRequirements = result.trim();
            if (themeRequirements.startsWith("{")) {
                // 如果返回的是JSON格式，尝试提取content字段
                try {
                    com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();
                    com.fasterxml.jackson.databind.JsonNode rootNode = objectMapper.readTree(themeRequirements);
                    if (rootNode.has("arguments") && rootNode.get("arguments").has("content")) {
                        themeRequirements = rootNode.get("arguments").get("content").asText();
                    }
                } catch (Exception e) {
                    log.error("解析主题分析结果失败: {}", e.getMessage(), e);
                }
            }
            
            log.info("主题分析成功，返回主题定制要求");
            return themeRequirements;
            
        } catch (Exception e) {
            log.error("使用AI分析主题失败: {}", e.getMessage(), e);
            return null;
        }
    }
    
}
