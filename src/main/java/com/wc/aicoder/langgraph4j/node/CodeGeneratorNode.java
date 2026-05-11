package com.wc.aicoder.langgraph4j.node;


import com.wc.aicoder.ai.tools.ToolExecutionListener;
import com.wc.aicoder.constant.AppConstant;
import com.wc.aicoder.core.AiCodeGeneratorFacade;
import com.wc.aicoder.core.VueProjectCodeGenerator;
import com.wc.aicoder.langgraph4j.model.QualityResult;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import com.wc.aicoder.utils.SpringContextUtil;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import reactor.core.publisher.Flux;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
public class CodeGeneratorNode {

    // Vue项目必须生成的8个文件
    public static final String[] VUE_PROJECT_REQUIRED_FILES = {
        "package.json",
        "vite.config.js",
        "index.html",
        "src/main.js",
        "src/App.vue",
        "src/router/index.js",
        "src/pages/Home.vue",
        "src/pages/About.vue"
    };

    public static AsyncNodeAction<MessagesState<String>> create(){

        return node_async(state -> {

            WorkflowContext context = WorkflowContext.getContext(state);
            log.info("[CodeGeneratorNode] ========== 开始执行代码生成节点 ==========");
            log.info("[CodeGeneratorNode] 当前步骤上下文: {}", context);
            
            CodeGenTypeEnum generationType = context.getCodeGenType();
            String userMessage = buildUserMessage(context, generationType);
            AiCodeGeneratorFacade codeGeneratorFacade = SpringContextUtil.getBean(AiCodeGeneratorFacade.class);
            ToolExecutionListener toolExecutionListener = SpringContextUtil.getBean(ToolExecutionListener.class);
            
            log.info("[CodeGeneratorNode] 生成类型: {} ({})", generationType.getValue(), generationType.getText());
            log.info("[CodeGeneratorNode] 用户消息长度: {} 字符", userMessage.length());
            log.info("[CodeGeneratorNode] 用户消息内容: {}", userMessage.substring(0, Math.min(1000, userMessage.length())) + (userMessage.length() > 1000 ? "..." : ""));

            Long appId = context.getAppId();
            if (appId == null) {
                log.error("[CodeGeneratorNode] appId为null，无法生成代码目录");
                throw new RuntimeException("appId为null，无法生成代码目录");
            }
            log.info("[CodeGeneratorNode] 使用appId: {}", appId);

            // 构建生成目录路径
            String generatedCodeDir;
            if (generationType == CodeGenTypeEnum.VUE_PROJECT) {
                generatedCodeDir = String.format("%s/vue_project_%d", AppConstant.CODE_OUTPUT_ROOT_DIR, appId);
            } else {
                // HTML 和 MULTI_FILE 类型：使用简化的目录名格式（html_{appId} 而不是 html_project_{appId}）
                generatedCodeDir = String.format("%s/%s_%d", AppConstant.CODE_OUTPUT_ROOT_DIR, generationType.getValue(), appId);
            }
            
            log.info("[CodeGeneratorNode] 生成目录路径: {}", generatedCodeDir);
            
            // 确保生成目录存在
            File dir = new File(generatedCodeDir);
            if (!dir.exists()) {
                boolean created = dir.mkdirs();
                log.info("[CodeGeneratorNode] 创建生成目录: {}, 结果: {}", generatedCodeDir, created);
            } else {
                log.info("[CodeGeneratorNode] 生成目录已存在: {}", generatedCodeDir);
            }

            // 根据生成类型选择不同的处理方式
            if (generationType == CodeGenTypeEnum.VUE_PROJECT) {
                // Vue项目使用专门的生成器，确保工具调用正确执行
                log.info("[CodeGeneratorNode] 使用 VueProjectCodeGenerator 生成 Vue 项目");
                VueProjectCodeGenerator vueGenerator = SpringContextUtil.getBean(VueProjectCodeGenerator.class);
                
                // 生成 Vue 项目
                Set<String> generatedFiles = vueGenerator.generateVueProject(
                    String.valueOf(appId), 
                    userMessage, 
                    generatedCodeDir,
                    context.getOriginalPrompt()
                );
                
                // 不要依赖补全机制，只使用 AI 生成的文件
                log.info("[CodeGeneratorNode] 所有 {} 个文件都已由 AI 生成", generatedFiles.size());
                
                // 验证项目完整性
                boolean isComplete = vueGenerator.validateProject(generatedCodeDir);
                log.info("[CodeGeneratorNode] 项目完整性验证结果: {}", isComplete);
                if (generatedFiles.isEmpty() || !isComplete) {
                    String error = "Vue 项目生成不完整，缺少关键文件";
                    context.setErrorMessage(error);
                    context.setQualityResult(QualityResult.builder()
                            .isValid(false)
                            .errors(java.util.List.of(error))
                            .suggestions(java.util.List.of("请重试代码生成并检查 AI 工具调用日志"))
                            .build());
                    throw new RuntimeException(error);
                }
                
            } else {
                // HTML 和 MULTI_FILE 类型使用原有的流式处理
                log.info("[CodeGeneratorNode] 使用流式处理生成代码...");
                long startTime = System.currentTimeMillis();
                
                Flux<String> codeStream = codeGeneratorFacade.generateAndSaveCodeStream(userMessage, generationType, appId);

                // 使用超时机制，最多等待5分钟
                codeStream
                    .timeout(Duration.ofMinutes(5))
                    .doOnNext(chunk -> {
                        log.debug("[CodeGeneratorNode] 收到AI输出流片段, 长度: {} 字符", chunk.length());
                    })
                    .doOnError(error -> {
                        if (error instanceof java.util.concurrent.TimeoutException) {
                            log.warn("[CodeGeneratorNode] AI代码生成超时");
                        } else {
                            log.error("[CodeGeneratorNode] AI代码生成出错: {}", error.getMessage(), error);
                        }
                    })
                    .blockLast();
                
                long endTime = System.currentTimeMillis();
                log.info("[CodeGeneratorNode] AI代码生成完成，耗时: {} 秒", (endTime - startTime) / 1000.0);
            }

            context.setCurrentStep("代码生成");
            context.setGeneratedCodeDir(generatedCodeDir);
            
            log.info("[CodeGeneratorNode] ========== 代码生成节点执行完成 ==========");
            log.info("[CodeGeneratorNode] 生成目录: {}", generatedCodeDir);

            return WorkflowContext.saveContext(context);
        });


    }

    private static String buildUserMessage(WorkflowContext context, CodeGenTypeEnum generationType){
        String userMessage;
        // Vue 项目严格使用“原始业务需求”作为用户消息，避免增强提示词导致语义混合。
        if (generationType == CodeGenTypeEnum.VUE_PROJECT) {
            userMessage = StrUtil.blankToDefault(context.getOriginalPrompt(), "");
        } else {
            userMessage = StrUtil.blankToDefault(context.getEnhancedPrompt(), "");
        }

        QualityResult qualityResult = context.getQualityResult();
        if(isQualityCheckFailed(qualityResult)){
            userMessage = StrUtil.blankToDefault(userMessage, "")
                    + "\n\n"
                    + buildErrorFixPrompt(qualityResult);
        }
        return userMessage;

    }

    private static boolean isQualityCheckFailed(QualityResult qualityResult){

        return qualityResult != null && !qualityResult.getIsValid() && qualityResult.getErrors() != null && !qualityResult.getErrors().isEmpty();
    }

    private static String buildErrorFixPrompt(QualityResult qualityResult) {

        StringBuilder errorInfo = new StringBuilder();

        errorInfo.append("\n\n## 上次生成的代码存在一下问题，请修复：\n");

        qualityResult.getErrors().forEach(error -> {
            errorInfo.append("_").append(error).append("\n");
        });

        if (qualityResult.getSuggestions() != null && !qualityResult.getSuggestions().isEmpty()) {

            errorInfo.append("\n修复建议\n");
            qualityResult.getSuggestions().forEach(suggestion -> {
                errorInfo.append("_").append(suggestion).append("\n");
            });

        }
        errorInfo.append("\n请根据上述问题和建议只修复有问题的文件，不要重新生成整个项目\n");
        errorInfo.append("\n只修改需要修复的文件，保持其他文件不变\n");
        return errorInfo.toString();

    }

    /**
     * @deprecated 该模板补全逻辑会弱化需求语义，不建议在生产工作流中使用。
     */
    @Deprecated
    public static void checkAndCompleteVueProjectFiles(String projectDir, String appId, ToolExecutionListener listener, String userRequirement) {
        log.info("[CodeGeneratorNode] ========== 检查Vue项目文件完整性 ==========");
        log.info("[CodeGeneratorNode] 项目目录: {}", projectDir);
        
        File dir = new File(projectDir);
        if (!dir.exists() || !dir.isDirectory()) {
            log.error("[CodeGeneratorNode] 项目目录不存在: {}", projectDir);
            return;
        }
        
        // 获取工具执行监听器中的生成统计
        if (listener != null) {
            log.info("[CodeGeneratorNode] 工具执行统计: {}", listener.getGenerationStats(appId));
            Set<String> generatedByTool = listener.getGeneratedFiles(appId);
            log.info("[CodeGeneratorNode] AI工具调用生成的文件: {}", generatedByTool);
        }
        
        // 检查每个文件是否存在且不为空
        int missingCount = 0;
        int aiGeneratedCount = 0;
        int completedCount = 0;
        
        for (String filePath : VUE_PROJECT_REQUIRED_FILES) {
            File file = new File(dir, filePath);
            boolean exists = file.exists();
            long size = exists ? file.length() : 0;
            
            log.info("[CodeGeneratorNode] 检查文件: {} - 存在: {}, 大小: {} bytes", filePath, exists, size);
            
            if (!exists || size == 0) {
                if (!exists) {
                    log.warn("[CodeGeneratorNode] 文件不存在，需要补全: {}", filePath);
                } else {
                    log.warn("[CodeGeneratorNode] 文件为空，需要补全: {}", filePath);
                }
                
                // 检查这个文件是否已经被AI工具调用生成过
                boolean wasGeneratedByAI = listener != null && listener.getGeneratedFiles(appId).contains(filePath);
                
                if (wasGeneratedByAI) {
                    log.warn("[CodeGeneratorNode] 文件 {} 曾被AI工具调用生成，但文件不存在或为空，可能是工具调用失败", filePath);
                }
                
                completeFileWithAI(dir, filePath, appId, wasGeneratedByAI, userRequirement);
                missingCount++;
            } else {
                // 文件存在且不为空
                boolean wasGeneratedByAI = listener != null && listener.getGeneratedFiles(appId).contains(filePath);
                if (wasGeneratedByAI) {
                    log.info("[CodeGeneratorNode] 文件 {} 由AI工具调用生成，大小: {} bytes", filePath, size);
                    aiGeneratedCount++;
                } else {
                    log.info("[CodeGeneratorNode] 文件 {} 已存在（可能由补全机制生成），大小: {} bytes", filePath, size);
                    completedCount++;
                }
            }
        }
        
        log.info("[CodeGeneratorNode] ========== 文件完整性检查完成 ==========");
        log.info("[CodeGeneratorNode] 统计: AI生成={}, 补全生成={}, 缺失={}, 总计={}", 
                aiGeneratedCount, completedCount, missingCount, VUE_PROJECT_REQUIRED_FILES.length);
        
        if (missingCount > 0) {
            log.warn("[CodeGeneratorNode] 补全了 {} 个缺失的文件", missingCount);
        } else {
            log.info("[CodeGeneratorNode] 所有 {} 个文件都已存在，项目完整", VUE_PROJECT_REQUIRED_FILES.length);
        }
    }
    
    /**
     * @deprecated 该模板补全逻辑会弱化需求语义，不建议在生产工作流中使用。
     */
    @Deprecated
    private static void completeFileWithAI(File projectDir, String filePath, String appId, boolean wasGeneratedByAI, String userRequirement) {
        log.info("[CodeGeneratorNode] ========== 开始补全文件 ==========");
        log.info("[CodeGeneratorNode] 文件路径: {}, 曾被AI生成: {}", filePath, wasGeneratedByAI);
        
        try {
            File file = new File(projectDir, filePath);
            file.getParentFile().mkdirs();
            
            // 构建补全提示词
            String prompt = buildCompletionPrompt(filePath, userRequirement);
            log.info("[CodeGeneratorNode] 使用AI补全文件: {}, 提示词: {}", filePath, prompt.substring(0, Math.min(50, prompt.length())) + "...");
            
            // 获取AI代码生成服务
            AiCodeGeneratorFacade codeGeneratorFacade = SpringContextUtil.getBean(AiCodeGeneratorFacade.class);
            
            // 生成文件内容
            log.info("[CodeGeneratorNode] 调用AI生成文件内容...");
            long startTime = System.currentTimeMillis();
            String content = codeGeneratorFacade.generateCode(prompt, CodeGenTypeEnum.VUE_PROJECT);
            long endTime = System.currentTimeMillis();
            
            log.info("[CodeGeneratorNode] AI生成完成，耗时: {} ms", endTime - startTime);
            
            // 写入文件
            if (content != null && !content.isEmpty()) {
                Files.write(file.toPath(), content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                log.info("[CodeGeneratorNode] AI补全文件成功: {}, 文件大小: {} bytes", filePath, content.length());
            } else {
                log.warn("[CodeGeneratorNode] AI生成内容为空，将使用默认模板: {}", filePath);
                // 如果AI生成失败，使用默认模板
                String defaultContent = getDefaultFileContent(filePath);
                Files.write(file.toPath(), defaultContent.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                log.info("[CodeGeneratorNode] 使用默认模板创建文件成功: {}, 文件大小: {} bytes", filePath, defaultContent.length());
            }
        } catch (Exception e) {
            log.error("[CodeGeneratorNode] AI补全文件失败: {} - {}", filePath, e.getMessage(), e);
            // 异常时使用默认模板
            try {
                createDefaultVueFile(projectDir, filePath);
            } catch (Exception ex) {
                log.error("[CodeGeneratorNode] 创建默认文件也失败: {} - {}", filePath, ex.getMessage(), ex);
            }
        }
        
        log.info("[CodeGeneratorNode] ========== 文件补全结束 ==========");
    }
    
    /**
     * @deprecated 该模板补全逻辑会弱化需求语义，不建议在生产工作流中使用。
     */
    @Deprecated
    private static String buildCompletionPrompt(String filePath, String userRequirement) {
        String basePrompt = "用户需求：" + (userRequirement != null ? userRequirement : "一个Vue 3项目") + "\n\n";
        
        switch (filePath) {
            case "package.json":
                return basePrompt + "直接返回一个Vue 3项目的package.json文件内容，包含Vue 3和Vue Router依赖，以及Vite构建工具配置，不要使用任何工具调用，只返回文件内容";
            case "vite.config.js":
                return basePrompt + "直接返回一个Vite配置文件内容，包含Vue插件和路径别名配置，不要使用任何工具调用，只返回文件内容";
            case "index.html":
                return basePrompt + "直接返回一个Vue项目的index.html入口文件内容，包含Vue应用的挂载点，根据用户需求定制标题，不要使用任何工具调用，只返回文件内容";
            case "src/main.js":
                return basePrompt + "直接返回一个Vue 3项目的main.js文件内容，导入Vue、App组件和路由配置，不要使用任何工具调用，只返回文件内容";
            case "src/App.vue":
                return basePrompt + "直接返回一个Vue 3项目的App.vue根组件内容，包含路由导航和路由视图，根据用户需求定制导航，不要使用任何工具调用，只返回文件内容";
            case "src/router/index.js":
                return basePrompt + "直接返回一个Vue Router配置文件内容，包含符合用户需求的路由配置，不要使用任何工具调用，只返回文件内容";
            case "src/pages/Home.vue":
                return basePrompt + "直接返回一个Vue 3项目的首页组件内容，根据用户需求定制内容（例如商品列表、商品展示等），不要使用任何工具调用，只返回文件内容";
            case "src/pages/About.vue":
                return basePrompt + "直接返回一个Vue 3项目的关于页面组件内容，根据用户需求定制内容，不要使用任何工具调用，只返回文件内容";
            default:
                return basePrompt + "直接返回一个Vue 3项目的" + filePath + "文件内容，根据用户需求定制，不要使用任何工具调用，只返回文件内容";
        }
    }
    
    /**
     * @deprecated 该模板补全逻辑会弱化需求语义，不建议在生产工作流中使用。
     */
    @Deprecated
    private static void createDefaultVueFile(File projectDir, String filePath) {
        log.info("[CodeGeneratorNode] 创建默认文件: {}", filePath);
        try {
            File file = new File(projectDir, filePath);
            file.getParentFile().mkdirs();
            
            String content = getDefaultFileContent(filePath);
            Files.write(file.toPath(), content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            log.info("[CodeGeneratorNode] 创建默认文件成功: {}, 文件大小: {} bytes", filePath, content.length());
        } catch (Exception e) {
            log.error("[CodeGeneratorNode] 创建默认文件失败: {} - {}", filePath, e.getMessage(), e);
        }
    }
    
    /**
     * @deprecated 该模板补全逻辑会弱化需求语义，不建议在生产工作流中使用。
     */
    @Deprecated
    private static String getDefaultFileContent(String filePath) {
        switch (filePath) {
            case "package.json":
                return "{\n" +
                       "  \"name\": \"vue-project\",\n" +
                       "  \"private\": true,\n" +
                       "  \"version\": \"0.0.0\",\n" +
                       "  \"type\": \"module\",\n" +
                       "  \"scripts\": {\n" +
                       "    \"dev\": \"vite\",\n" +
                       "    \"build\": \"vite build\",\n" +
                       "    \"preview\": \"vite preview\"\n" +
                       "  },\n" +
                       "  \"dependencies\": {\n" +
                       "    \"vue\": \"^3.3.4\",\n" +
                       "    \"vue-router\": \"^4.2.4\"\n" +
                       "  },\n" +
                       "  \"devDependencies\": {\n" +
                       "    \"@vitejs/plugin-vue\": \"^4.2.3\",\n" +
                       "    \"vite\": \"^4.4.5\"\n" +
                       "  }\n" +
                       "}\n";
                        
            case "vite.config.js":
                return "import { defineConfig } from 'vite'\n" +
                       "import vue from '@vitejs/plugin-vue'\n" +
                       "import { fileURLToPath, URL } from 'node:url'\n\n" +
                       "export default defineConfig({\n" +
                       "  base: './',\n" +
                       "  plugins: [vue()],\n" +
                       "  resolve: {\n" +
                       "    alias: {\n" +
                       "      '@': fileURLToPath(new URL('./src', import.meta.url))\n" +
                       "    }\n" +
                       "  }\n" +
                       ")\n";
                        
            case "index.html":
                return "<!DOCTYPE html>\n" +
                       "<html lang=\"zh-CN\">\n" +
                       "  <head>\n" +
                       "    <meta charset=\"UTF-8\" />\n" +
                       "    <link rel=\"icon\" type=\"image/svg+xml\" href=\"/vite.svg\" />\n" +
                       "    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\" />\n" +
                       "    <title>Vue 项目</title>\n" +
                       "  </head>\n" +
                       "  <body>\n" +
                       "    <div id=\"app\"></div>\n" +
                       "    <script type=\"module\" src=\"/src/main.js\"></script>\n" +
                       "  </body>\n" +
                       "</html>\n";
                        
            case "src/main.js":
                return "import { createApp } from 'vue'\n" +
                       "import App from './App.vue'\n" +
                       "import router from './router'\n\n" +
                       "const app = createApp(App)\n\n" +
                       "app.use(router)\n" +
                       "app.mount('#app')\n";
                        
            case "src/App.vue":
                return "<template>\n" +
                       "  <div class=\"app\">\n" +
                       "    <nav>\n" +
                       "      <router-link to=\"/\">首页</router-link>\n" +
                       "      <router-link to=\"/about\">关于</router-link>\n" +
                       "    </nav>\n" +
                       "    <router-view />\n" +
                       "  </div>\n" +
                       "</template>\n\n" +
                       "<script setup>\n" +
                       "</script>\n\n" +
                       "<style>\n" +
                       ".app {\n" +
                       "  font-family: Arial, sans-serif;\n" +
                       "  max-width: 1200px;\n" +
                       "  margin: 0 auto;\n" +
                       "  padding: 20px;\n" +
                       "}\n\n" +
                       "nav {\n" +
                       "  margin-bottom: 20px;\n" +
                       "}\n\n" +
                       "nav a {\n" +
                       "  margin-right: 20px;\n" +
                       "  text-decoration: none;\n" +
                       "  color: #333;\n" +
                       "}\n\n" +
                       "nav a:hover {\n" +
                       "  color: #646cff;\n" +
                       "}\n" +
                       "</style>\n";
                        
            case "src/router/index.js":
                return "import { createRouter, createWebHashHistory } from 'vue-router'\n\n" +
                       "const router = createRouter({\n" +
                       "  history: createWebHashHistory(),\n" +
                       "  routes: [\n" +
                       "    {\n" +
                       "      path: '/',\n" +
                       "      name: 'home',\n" +
                       "      component: () => import('../pages/Home.vue')\n" +
                       "    },\n" +
                       "    {\n" +
                       "      path: '/about',\n" +
                       "      name: 'about',\n" +
                       "      component: () => import('../pages/About.vue')\n" +
                       "    }\n" +
                       "  ]\n" +
                       "})\n\n" +
                       "export default router\n";
                        
            case "src/pages/Home.vue":
                return "<template>\n" +
                       "  <div class=\"home\">\n" +
                       "    <h1>首页</h1>\n" +
                       "    <p>欢迎来到 Vue 项目！</p>\n" +
                       "    <img src=\"https://picsum.photos/800/600\" alt=\"首页图片\" />\n" +
                       "  </div>\n" +
                       "</template>\n\n" +
                       "<script setup>\n" +
                       "</script>\n\n" +
                       "<style scoped>\n" +
                       ".home {\n" +
                       "  padding: 20px;\n" +
                       "  background-color: #f5f5f5;\n" +
                       "  border-radius: 8px;\n" +
                       "}\n\n" +
                       "h1 {\n" +
                       "  color: #646cff;\n" +
                       "}\n" +
                       "</style>\n";
                        
            case "src/pages/About.vue":
                return "<template>\n" +
                       "  <div class=\"about\">\n" +
                       "    <h1>关于我们</h1>\n" +
                       "    <p>这是一个 Vue 3 项目示例</p>\n" +
                       "    <img src=\"https://picsum.photos/800/600?random=1\" alt=\"关于页面图片\" />\n" +
                       "  </div>\n" +
                       "</template>\n\n" +
                       "<script setup>\n" +
                       "</script>\n\n" +
                       "<style scoped>\n" +
                       ".about {\n" +
                       "  padding: 20px;\n" +
                       "  background-color: #f5f5f5;\n" +
                       "  border-radius: 8px;\n" +
                       "}\n\n" +
                       "h1 {\n" +
                       "  color: #646cff;\n" +
                       "}\n" +
                       "</style>\n";
                        
            default:
                return "";
        }
    }

}
