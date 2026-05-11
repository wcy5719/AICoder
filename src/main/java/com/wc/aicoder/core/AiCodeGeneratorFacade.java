package com.wc.aicoder.core;

import cn.hutool.ai.core.Message;
import cn.hutool.core.io.FileUtil;
import cn.hutool.json.JSONUtil;
import com.wc.aicoder.ai.aiservice.AiCodeGeneratorService;
import com.wc.aicoder.ai.aiservice.AiCodeGeneratorServiceFactory;
import com.wc.aicoder.ai.constant.AppConstant;
import com.wc.aicoder.ai.model.HtmlCodeResult;
import com.wc.aicoder.ai.model.MultiFileCodeResult;
import com.wc.aicoder.ai.model.message.AiResponseMessage;
import com.wc.aicoder.ai.model.message.ToolExecuteMessage;
import com.wc.aicoder.ai.model.message.ToolRequestMessage;
import com.wc.aicoder.core.builder.VueProjectBuilder;
import com.wc.aicoder.core.parser.CodeParserExecutor;
import com.wc.aicoder.core.saver.CodeFileSaverExecutor;
import com.wc.aicoder.dev.langchain4j.service.TokenStream;
import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import dev.langchain4j.model.chat.response.ChatResponse;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;

import javax.swing.text.html.HTML;
import java.io.File;
import java.io.Serial;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import dev.langchain4j.service.tool.ToolExecution;
import com.wc.aicoder.ai.tools.ToolExecutionListener;

@Service
@Slf4j
public class AiCodeGeneratorFacade {
    private static final Duration VUE_STREAM_HARD_TIMEOUT = Duration.ofMinutes(10);

    @Resource
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory; //需要一个工厂类

    @Resource
    private com.wc.aicoder.ai.aiservice.AiModifyCodeServiceFactory aiModifyCodeServiceFactory; //代码修改服务工厂

    @Resource
    private VueProjectBuilder vueProjectBuilder;//Vue 项目的构建者
    
    @Resource
    private ToolExecutionListener toolExecutionListener;//工具执行监听器

    public File generateAndSaveCode(String userMessage, CodeGenTypeEnum codeGenTypeEnum,Long appId) {
        return generateAndSaveCode(userMessage, codeGenTypeEnum, String.valueOf(appId));
    }

    public File generateAndSaveCode(String userMessage, CodeGenTypeEnum codeGenTypeEnum, String appId) {

        if(codeGenTypeEnum == null){

            throw new BusinessException(ErrorCode.PARAMS_ERROR,"生成类型不能为空");
        }

        //现在对工厂类的理解更加深刻了！你看这个appId就很自然：工厂生产的东西都带有自己的编号的
        AiCodeGeneratorService aiCodeGeneratorService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId,codeGenTypeEnum);

        try {
            Long appIdLong = Long.parseLong(appId);
            return switch(codeGenTypeEnum){

                case HTML -> {
                    HtmlCodeResult htmlCodeResult = aiCodeGeneratorService.generateHtmlCodeResult(appId, userMessage);
                    yield CodeFileSaverExecutor.executeSaver(htmlCodeResult,CodeGenTypeEnum.HTML,appIdLong);
                }

                case MULTI_FILE -> {

                    MultiFileCodeResult multiFileCodeResult = aiCodeGeneratorService.generateMultiFileCodeResult(appId, userMessage);
                    yield CodeFileSaverExecutor.executeSaver(multiFileCodeResult,CodeGenTypeEnum.MULTI_FILE,appIdLong);
                }

                case VUE_PROJECT -> {
                    // Vue项目生成使用流式API，这里直接返回项目目录
                    String projectPath = AppConstant.CODE_OUTPUT_ROOT_DIR + "/vue_project_" + appIdLong;
                    yield new File(projectPath);
                }

                default -> throw new BusinessException(ErrorCode.PARAMS_ERROR,"不支持的生成类型: " + codeGenTypeEnum.getValue());
            };
        } catch (NumberFormatException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"appId格式错误: " + e.getMessage());
        }
    }

    //改成流式输出，除了需要将返回类型修改之外还需要使用专门的处理方法（AI的响应都是一种流格式）
    public Flux<String> generateAndSaveCodeStream(String userMessage, CodeGenTypeEnum codeGenTypeEnum, Long appId) {
        return generateAndSaveCodeStream(userMessage, codeGenTypeEnum, String.valueOf(appId));
    }

    public Flux<String> generateAndSaveCodeStream(String userMessage, CodeGenTypeEnum codeGenTypeEnum, String appId) {

        if (codeGenTypeEnum == null) {

            throw new BusinessException(ErrorCode.PARAMS_ERROR, "生成类型不能为空");
        }

        // 直接使用用户消息，AI会通过工具自己读取现有代码
        String enhancedUserMessage = userMessage;

        //现在对工厂类的理解更加深刻了！你看这个appId就很自然：工厂生产的东西都带有自己的编号的
        AiCodeGeneratorService aiCodeGeneratorService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId, codeGenTypeEnum);

        try {
            Long appIdLong = Long.parseLong(appId);
            return switch (codeGenTypeEnum) {

                case HTML -> {
                    Flux<String> htmlCodeResult = aiCodeGeneratorService.generateHtmlCodeStream(appId, enhancedUserMessage);
                    yield processCodeStream(htmlCodeResult, CodeGenTypeEnum.HTML, appIdLong);
                }

                case MULTI_FILE -> {

                    Flux<String> multiFileCodeResult = aiCodeGeneratorService.generateMultiFileCodeStream(appId, enhancedUserMessage);
                    yield processCodeStream(multiFileCodeResult, CodeGenTypeEnum.MULTI_FILE, appIdLong);
                }

                case VUE_PROJECT -> {
                    // 使用流式响应来处理Vue项目的代码生成，让LangChain4j自动处理工具调用
                    yield Flux.create(sink -> {
                        AtomicBoolean terminated = new AtomicBoolean(false);
                        AtomicReference<Disposable> aiSubscriptionRef = new AtomicReference<>();
                        Disposable heartbeat = Flux.interval(Duration.ofSeconds(5))
                                .subscribe(tick -> {
                                    if (!terminated.get()) {
                                        sink.next("[STREAM_KEEPALIVE] vue_project_generating");
                                    }
                                });
                        Disposable hardTimeout = Flux.interval(VUE_STREAM_HARD_TIMEOUT)
                                .take(1)
                                .subscribe(tick -> {
                                    if (terminated.compareAndSet(false, true)) {
                                        Disposable aiSubscription = aiSubscriptionRef.get();
                                        if (aiSubscription != null) {
                                            aiSubscription.dispose();
                                        }
                                        heartbeat.dispose();
                                        sink.error(new RuntimeException("Vue 生成流超过 " + VUE_STREAM_HARD_TIMEOUT.toMinutes() + " 分钟未结束，已强制终止"));
                                    }
                                });
                        try {
                            // 调用AI生成代码，使用流式响应，LangChain4j会自动处理工具调用
                            Flux<String> vueProjectCodeStream = aiCodeGeneratorService.generateVueProjectCodeStream(appId, enhancedUserMessage);
                            Disposable aiSubscription = vueProjectCodeStream.subscribe(
                                chunk -> {
                                    if (chunk != null && !chunk.isEmpty()) {
                                        sink.next(chunk);
                                    }
                                },
                                error -> {
                                    log.error("Vue项目代码生成失败：{}", error.getMessage());
                                    terminated.set(true);
                                    hardTimeout.dispose();
                                    heartbeat.dispose();
                                    sink.error(error);
                                },
                                () -> {
                                    terminated.set(true);
                                    hardTimeout.dispose();
                                    heartbeat.dispose();
                                    sink.complete();
                                    // 执行 Vue 项目构建（异步执行，确保预览时项目已就绪）
                                    String projectPath = AppConstant.CODE_OUTPUT_ROOT_DIR + "/vue_project_" + appIdLong;
                                    try {
                                        vueProjectBuilder.buildProject(projectPath);
                                        log.info("Vue项目构建完成，路径：{}", projectPath);
                                    } catch (Exception e) {
                                        log.error("Vue项目构建失败：{}", e.getMessage());
                                    }
                                }
                            );
                            aiSubscriptionRef.set(aiSubscription);
                            sink.onCancel(() -> {
                                terminated.set(true);
                                hardTimeout.dispose();
                                heartbeat.dispose();
                                aiSubscription.dispose();
                            });
                        } catch (Exception e) {
                            log.error("Vue项目代码生成失败：{}", e.getMessage());
                            terminated.set(true);
                            hardTimeout.dispose();
                            heartbeat.dispose();
                            sink.error(e);
                        }
                    });
                }

                default -> {
                    String errorMessage = "不支持的生成类型" + codeGenTypeEnum.getValue();
                    throw new BusinessException(ErrorCode.SYSTEM_ERROR,errorMessage);
                }
            };
        } catch (NumberFormatException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"appId格式错误: " + e.getMessage());
        }
    }

    /**
     * 读取现有的HTML代码文件
     * @param appId 应用ID
     * @return 现有代码内容，如果不存在则返回空字符串
     */
    private String readExistingHtmlCode(Long appId) {
        try {
            String codeType = CodeGenTypeEnum.HTML.getValue();
            String uniqueDirName = codeType + "_" + appId;
            String dirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + uniqueDirName;
            File htmlFile = new File(dirPath, "index.html");
            if (htmlFile.exists() && htmlFile.isFile()) {
                return FileUtil.readString(htmlFile, StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            log.error("读取现有HTML代码失败：{}", e.getMessage());
        }
        return "";
    }

    private Flux<String> processCodeStream(Flux<String> codeStream, CodeGenTypeEnum codeGenTypeEnum, Long appId) {

        StringBuilder stringBuilder = new StringBuilder();
        return codeStream.doOnNext(chunk -> {

            stringBuilder.append(chunk);
        }).doOnComplete(() -> {
            try{
                String completeCode = stringBuilder.toString();

                Object parsedResult = CodeParserExecutor.executeParser(completeCode,codeGenTypeEnum);

                File saveDir = CodeFileSaverExecutor.executeSaver(parsedResult,codeGenTypeEnum,appId);

                log.info("保存成功，目录为{}",saveDir.getAbsolutePath());

            }catch (Exception e){
                log.error("保存失败：{}",e.getMessage());
            }
        });
    }
    
    /**
     * 生成代码内容
     * @param prompt 提示词
     * @param codeGenTypeEnum 代码生成类型
     * @return 生成的代码内容
     */
    public String generateCode(String prompt, CodeGenTypeEnum codeGenTypeEnum) {
        // 使用临时appId
        String tempAppId = String.valueOf(System.currentTimeMillis());
        
        AiCodeGeneratorService aiCodeGeneratorService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(tempAppId, codeGenTypeEnum);
        
        try {
            // 生成代码 - 直接返回String
            String content = aiCodeGeneratorService.generateCode(tempAppId, prompt);
            
            if (content != null && !content.isEmpty()) {
                // 处理Markdown代码块格式
                content = extractCodeFromMarkdown(content);
                return content;
            }
        } catch (Exception e) {
            log.error("生成代码失败：{}", e.getMessage());
        }
        
        return null;
    }
    
    /**
     * 从Markdown代码块中提取实际代码
     * @param content AI返回的内容
     * @return 提取后的代码
     */
    private String extractCodeFromMarkdown(String content) {
        if (content == null || content.isEmpty()) {
            return content;
        }
        
        // 移除代码块标记 ```vue 或 ```
        String result = content.trim();
        
        // 处理 ```vue 或 ```javascript 等格式
        if (result.startsWith("```")) {
            int firstNewLine = result.indexOf('\n');
            if (firstNewLine > 0) {
                result = result.substring(firstNewLine + 1);
            }
        }
        
        // 移除末尾的 ```
        if (result.endsWith("```")) {
            result = result.substring(0, result.length() - 3).trim();
        }
        
        // 处理转义的换行符（如果有）
        result = result.replace("\\n", "\n");
        result = result.replace("\\t", "\t");
        
        log.debug("提取后的代码长度: {} 字符", result.length());
        return result;
    }

    /**
     * 修改并保存代码（流式响应）
     * 与generateAndSaveCodeStream不同，这个方法使用专门的修改提示词，引导AI进行局部修改
     * @param userMessage 用户的修改需求
     * @param codeGenTypeEnum 代码生成类型
     * @param appId 应用ID
     * @return 流式响应
     */
    public Flux<String> modifyAndSaveCodeStream(String userMessage, CodeGenTypeEnum codeGenTypeEnum, Long appId) {
        return modifyAndSaveCodeStream(userMessage, codeGenTypeEnum, String.valueOf(appId));
    }

    /**
     * 修改并保存代码（流式响应）
     * @param userMessage 用户的修改需求
     * @param codeGenTypeEnum 代码生成类型
     * @param appId 应用ID
     * @return 流式响应
     */
    public Flux<String> modifyAndSaveCodeStream(String userMessage, CodeGenTypeEnum codeGenTypeEnum, String appId) {
        if (codeGenTypeEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "代码类型不能为空");
        }

        // 获取AI修改服务
        com.wc.aicoder.ai.aiservice.AiModifyCodeService aiModifyCodeService = aiModifyCodeServiceFactory.getAiModifyCodeService(appId);

        try {
            Long appIdLong = Long.parseLong(appId);
            return switch (codeGenTypeEnum) {
                case VUE_PROJECT -> {
                    // 使用流式响应来处理 Vue 项目的代码修改
                    yield Flux.create(sink -> {
                        AtomicBoolean terminated = new AtomicBoolean(false);
                        AtomicReference<Disposable> aiSubscriptionRef = new AtomicReference<>();
                        
                        Disposable heartbeat = Flux.interval(Duration.ofSeconds(5))
                                .subscribe(tick -> {
                                    if (!terminated.get()) {
                                        sink.next("[STREAM_KEEPALIVE] vue_project_modifying");
                                    }
                                });
                        Disposable hardTimeout = Flux.interval(VUE_STREAM_HARD_TIMEOUT)
                                .take(1)
                                .subscribe(tick -> {
                                    if (terminated.compareAndSet(false, true)) {
                                        Disposable aiSubscription = aiSubscriptionRef.get();
                                        if (aiSubscription != null) {
                                            aiSubscription.dispose();
                                        }
                                        heartbeat.dispose();
                                        sink.error(new RuntimeException("Vue 修改流超过 " + VUE_STREAM_HARD_TIMEOUT.toMinutes() + " 分钟未结束，已强制终止"));
                                    }
                                });
                        try {
                            // 调用 AI 修改代码，使用流式响应
                            // 根据应用类型选择不同的方法
                            Flux<String> projectCodeStream = switch (codeGenTypeEnum) {
                                case VUE_PROJECT -> aiModifyCodeService.modifyVueProjectCodeStream(appId, userMessage);
                                case HTML -> aiModifyCodeService.modifyHtmlProjectCodeStream(appId, userMessage);
                                case MULTI_FILE -> aiModifyCodeService.modifyHtmlProjectCodeStream(appId, userMessage); // 多文件项目也使用 HTML 提示词
                            };
                            Flux<String> vueProjectCodeStream = projectCodeStream;

                            Disposable aiSubscription = vueProjectCodeStream.subscribe(
                                chunk -> {
                                    if (chunk != null && !chunk.isEmpty()) {
                                        sink.next(chunk);
                                    }
                                },
                                error -> {
                                    log.error("Vue 项目代码修改失败：{}", error.getMessage());
                                    terminated.set(true);
                                    hardTimeout.dispose();
                                    heartbeat.dispose();
                                    sink.error(error);
                                },
                                () -> {
                                    terminated.set(true);
                                    hardTimeout.dispose();
                                    heartbeat.dispose();
                                    sink.complete();
                                    // 执行 Vue 项目构建和自动部署（异步执行，确保预览时项目已就绪）
                                    String projectPath = AppConstant.CODE_OUTPUT_ROOT_DIR + "/vue_project_" + appIdLong;
                                    try {
                                        // 1. 构建项目
                                        boolean buildSuccess = vueProjectBuilder.buildProject(projectPath);
                                        if (buildSuccess) {
                                            log.info("Vue 项目构建完成，路径：{}", projectPath);
                                            
                                            // 2. 自动部署到 deploy 目录
                                            try {
                                                String sourceDirName = "vue_project_" + appIdLong;
                                                String sourceDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + sourceDirName;
                                                String deployDirName = "deploy_" + sourceDirName;
                                                String deployDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + deployDirName;
                                                
                                                File sourceDir = new File(sourceDirPath);
                                                File deployDir = new File(deployDirPath);
                                                
                                                // 检查是否有 dist 目录
                                                File distDir = new File(sourceDir, "dist");
                                                if (distDir.exists() && distDir.isDirectory()) {
                                                    sourceDir = distDir;
                                                }
                                                
                                                if (sourceDir.exists() && sourceDir.isDirectory()) {
                                                    if (!deployDir.exists()) {
                                                        deployDir.mkdirs();
                                                    }
                                                    cn.hutool.core.io.FileUtil.copyContent(sourceDir, deployDir, true);
                                                    log.info("Vue 项目自动部署成功，源目录：{}, 目标目录：{}", sourceDirPath, deployDirPath);
                                                }
                                            } catch (Exception e) {
                                                log.error("Vue 项目自动部署失败：{}", e.getMessage(), e);
                                            }
                                        } else {
                                            log.error("Vue 项目构建失败，跳过自动部署，路径：{}", projectPath);
                                        }
                                    } catch (Exception e) {
                                        log.error("Vue 项目构建失败：{}", e.getMessage(), e);
                                    }
                                }
                            );
                            aiSubscriptionRef.set(aiSubscription);
                            sink.onCancel(() -> {
                                terminated.set(true);
                                hardTimeout.dispose();
                                heartbeat.dispose();
                                aiSubscription.dispose();
                            });
                        } catch (Exception e) {
                            log.error("Vue 项目代码修改失败：{}", e.getMessage());
                            terminated.set(true);
                            hardTimeout.dispose();
                            heartbeat.dispose();
                            sink.error(e);
                        }
                    });
                }

                case HTML, MULTI_FILE -> {
                    // 对于 HTML 和 MULTI_FILE 类型，使用 HTML 项目修改服务
                    yield Flux.create(sink -> {
                        try {
                            // 获取工具执行前的记录数
                            int toolExecutionsBefore = toolExecutionListener.getGeneratedFiles(appId).size();
                            log.info("[代码修改] appId={}, 修改前文件数：{}", appId, toolExecutionsBefore);
                            
                            // 根据应用类型选择正确的 AI 方法
                            Flux<String> codeStream = switch (codeGenTypeEnum) {
                                case HTML, MULTI_FILE -> aiModifyCodeService.modifyHtmlProjectCodeStream(appId, userMessage);
                                default -> aiModifyCodeService.modifyVueProjectCodeStream(appId, userMessage);
                            };
                            
                            codeStream.subscribe(
                                chunk -> {
                                    if (chunk != null && !chunk.isEmpty()) {
                                        sink.next(chunk);
                                    }
                                },
                                error -> {
                                    log.error("代码修改失败：{}", error.getMessage());
                                    sink.error(error);
                                },
                                () -> {
                                    // 检查是否有工具调用
                                    int toolExecutionsAfter = toolExecutionListener.getGeneratedFiles(appId).size();
                                    log.info("[代码修改] appId={}, 修改后文件数：{}", appId, toolExecutionsAfter);
                                    
                                    if (toolExecutionsAfter <= toolExecutionsBefore) {
                                        log.warn("[代码修改] 检测到 AI 未调用工具，正在使用非流式方法重新调用...");
                                        try {
                                            // 使用非流式方法重新调用，强制等待工具执行
                                            // 根据应用类型选择正确的 AI 方法
                                            String result = switch (codeGenTypeEnum) {
                                                case HTML, MULTI_FILE -> aiModifyCodeService.modifyHtmlProjectCode(appId, userMessage);
                                                default -> aiModifyCodeService.modifyVueProjectCode(appId, userMessage);
                                            };
                                            log.info("[代码修改] 非流式调用完成：{}", result);
                                            
                                            // 再次检查工具执行情况
                                            int toolExecutionsFinal = toolExecutionListener.getGeneratedFiles(appId).size();
                                            if (toolExecutionsFinal > toolExecutionsAfter) {
                                                log.info("[代码修改] 成功！工具已执行");
                                                sink.next("[SUCCESS] 工具调用成功，文件已修改");
                                            } else {
                                                log.error("[代码修改] 失败！非流式调用后工具仍未执行");
                                                sink.next("[ERROR] 工具调用失败，AI 未执行文件修改操作");
                                            }
                                        } catch (Exception e) {
                                            log.error("[代码修改] 非流式调用失败：{}", e.getMessage(), e);
                                            sink.next("[ERROR] 工具调用失败：" + e.getMessage());
                                        }
                                    } else {
                                        log.info("[代码修改] 成功！工具已执行");
                                    }
                                    
                                    sink.complete();
                                    
                                    // 自动部署到 deploy 目录（异步执行）
                                    try {
                                        String codeGenType = "html"; // HTML 和 MULTI_FILE 都使用 html 目录
                                        String sourceDirName = codeGenType + "_" + appId;
                                        String sourceDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + sourceDirName;
                                        String deployDirName = "deploy_" + sourceDirName;
                                        String deployDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + deployDirName;
                                        
                                        File sourceDir = new File(sourceDirPath);
                                        File deployDir = new File(deployDirPath);
                                        
                                        if (sourceDir.exists() && sourceDir.isDirectory()) {
                                            if (!deployDir.exists()) {
                                                deployDir.mkdirs();
                                            }
                                            cn.hutool.core.io.FileUtil.copyContent(sourceDir, deployDir, true);
                                            log.info("HTML 项目自动部署成功，源目录：{}, 目标目录：{}", sourceDirPath, deployDirPath);
                                        }
                                    } catch (Exception e) {
                                        log.error("HTML 项目自动部署失败：{}", e.getMessage(), e);
                                    }
                                }
                            );
                        } catch (Exception e) {
                            log.error("代码修改失败：{}", e.getMessage(), e);
                            sink.error(e);
                        }
                    });
                }

                default -> {
                    String errorMessage = "不支持的代码类型" + codeGenTypeEnum.getValue();
                    throw new BusinessException(ErrorCode.SYSTEM_ERROR, errorMessage);
                }
            };
        } catch (NumberFormatException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "appId格式错误: " + e.getMessage());
        }
    }

}
