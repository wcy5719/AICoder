package com.wc.aicoder.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.wc.aicoder.ai.aiservice.AiCodeGenTypeRoutingService;
import com.wc.aicoder.ai.aiservice.AiCodeGenTypeRoutingServiceFactory;
import com.wc.aicoder.ai.aiservice.AiCodeGeneratorServiceFactory;
import com.wc.aicoder.constant.AppConstant;
import com.wc.aicoder.core.AiCodeGeneratorFacade;
import com.wc.aicoder.core.builder.VueProjectBuilder;
import com.wc.aicoder.core.handler.StreamHandlerExecutor;
import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.exception.ThrowUtils;
import com.wc.aicoder.mapper.AppMapper;
import com.wc.aicoder.model.dto.app.AppAddRequest;
import com.wc.aicoder.model.entity.App;
import com.wc.aicoder.model.entity.User;
import com.wc.aicoder.model.enums.ChatHistoryMessageTypeEnum;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import com.wc.aicoder.model.vo.AppVO;
import com.wc.aicoder.model.vo.UserVO;
import com.wc.aicoder.monitor.MonitorContext;
import com.wc.aicoder.monitor.MonitorContextHolder;
import com.wc.aicoder.service.AppService;
import com.wc.aicoder.service.ChatHistoryService;
import com.wc.aicoder.service.ScreenshotService;
import com.wc.aicoder.service.UserService;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import reactor.core.publisher.Flux;

import java.io.File;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class AppServiceImpl extends ServiceImpl<AppMapper, App> implements AppService {

    @Value("${code.deploy-host:http://localhost:8123}")//注意这里的注解不会要和Lombok的搞混了
    private String deployHost;

    @Resource
    private UserService userService;

    @Resource
    private AiCodeGeneratorFacade aiCodeGeneratorFacade;

    @Resource
    private ChatHistoryService chatHistoryService;

    @Resource
    private StreamHandlerExecutor streamHandlerExecutor;

    @Resource
    private VueProjectBuilder vueProjectBuilder;

    @Resource
    private ScreenshotService screenshotService;

    @Resource
    private AiCodeGenTypeRoutingServiceFactory aiCodeGenTypeRoutingServiceFactory;
    
    @Resource
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Override

    //可视化编辑，将生成的应用实时展示，并且可以自由选择网页元素和AI对话
    public Flux<String> chatToGenCode(Long appId, String message, User loginUser){
        try {
            /*
                1.先做参数校验：排除错误请求
             */
            ThrowUtils.throwIf(appId == null || appId <= 0 , ErrorCode.PARAMS_ERROR,"应用ID错误");
            ThrowUtils.throwIf(StrUtil.isBlankIfStr(message),ErrorCode.PARAMS_ERROR,"提示词不能为空");

            System.out.println("开始处理代码生成请求，appId: " + appId + ", message: " + message);
            log.info("开始处理代码生成请求，appId: {}, message: {}", appId, message);

            //2.查询应用消息
            App app = this.getById(appId);
            ThrowUtils.throwIf(app == null ,ErrorCode.NOT_FOUND_ERROR,"APP不存在");

            System.out.println("应用信息: id=" + app.getId() + ", name=" + app.getAppName() + ", codeGenType=" + app.getCodeGenType());
            log.info("应用信息: id={}, name={}, codeGenType={}", app.getId(), app.getAppName(), app.getCodeGenType());

            //3.权限验证
            if(!app.getUserId().equals(loginUser.getId())){
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR,"没有权限访问");
            }

            //4.获取应用的代码生成类型
            String codeGenType = app.getCodeGenType();
            System.out.println("应用代码生成类型: " + codeGenType);
            log.info("应用代码生成类型: {}", codeGenType);
            CodeGenTypeEnum codeGenTypeEnum = CodeGenTypeEnum.getEnumByValue(codeGenType);
            if(codeGenTypeEnum==null){
                throw new BusinessException(ErrorCode.PARAMS_ERROR,"应用代码生成类型错误");
            }

            System.out.println("解析后的代码生成类型: " + codeGenTypeEnum.getValue());
            log.info("解析后的代码生成类型: {}", codeGenTypeEnum.getValue());

            //5.在调用AI之前，先保存用户信息到数据库中
            chatHistoryService.addChatMessage(appId,message, ChatHistoryMessageTypeEnum.USER.getValue(),loginUser.getId());
            System.out.println("已保存用户消息到数据库");
            log.info("已保存用户消息到数据库");

            //6.设置监控上下文
            MonitorContextHolder.setContext(
                    MonitorContext.builder()
                            .userId(loginUser.getId().toString())
                            .appId(appId.toString())
                            .build()
            );
            System.out.println("已设置监控上下文");
            log.info("已设置监控上下文");

            //7.调用AI来流式生成代码
            System.out.println("开始调用AI生成代码");
            log.info("开始调用AI生成代码");
            Flux<String> codeStream = aiCodeGeneratorFacade.generateAndSaveCodeStream(message,codeGenTypeEnum, appId);
            System.out.println("AI代码生成服务调用成功");
            log.info("AI代码生成服务调用成功");

            //8.收集AI的流式响应到，然后保存以后记录到历史对话中
            System.out.println("开始处理AI响应流");
            log.info("开始处理AI响应流");
            return streamHandlerExecutor.doExecute(codeStream, chatHistoryService, appId, loginUser, codeGenTypeEnum)
                    .doFinally(signalType -> {
                        MonitorContextHolder.clearContext();//响应结束的时候进行清理
                        System.out.println("代码生成请求处理完成");
                        log.info("代码生成请求处理完成");
                    });
        } catch (Exception e) {
            System.out.println("代码生成失败: " + e.getMessage());
            e.printStackTrace();
            log.error("代码生成失败: {}", e.getMessage(), e);
            return Flux.error(e);
        }

    }

    @Override
    public Flux<String> chatToModifyCode(Long appId, String message, User loginUser) {
        try {
            /*
                1.先做参数校验：排除错误请求
             */
            ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用ID错误");
            ThrowUtils.throwIf(StrUtil.isBlankIfStr(message), ErrorCode.PARAMS_ERROR, "提示词不能为空");

            System.out.println("开始处理代码修改请求，appId: " + appId + ", message: " + message);
            log.info("开始处理代码修改请求，appId: {}, message: {}", appId, message);

            //2.查询应用消息
            App app = this.getById(appId);
            ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "APP不存在");

            System.out.println("应用信息: id=" + app.getId() + ", name=" + app.getAppName() + ", codeGenType=" + app.getCodeGenType());
            log.info("应用信息: id={}, name={}, codeGenType={}", app.getId(), app.getAppName(), app.getCodeGenType());

            //3.权限验证
            if (!app.getUserId().equals(loginUser.getId())) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "没有权限访问");
            }

            //4.获取应用的代码生成类型
            String codeGenType = app.getCodeGenType();
            System.out.println("应用代码生成类型: " + codeGenType);
            log.info("应用代码生成类型: {}", codeGenType);
            CodeGenTypeEnum codeGenTypeEnum = CodeGenTypeEnum.getEnumByValue(codeGenType);
            if (codeGenTypeEnum == null) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "应用代码生成类型错误");
            }

            System.out.println("解析后的代码生成类型: " + codeGenTypeEnum.getValue());
            log.info("解析后的代码生成类型: {}", codeGenTypeEnum.getValue());

            //5.在调用AI之前，先保存用户信息到数据库中
            chatHistoryService.addChatMessage(appId, message, ChatHistoryMessageTypeEnum.USER.getValue(), loginUser.getId());
            System.out.println("已保存用户消息到数据库");
            log.info("已保存用户消息到数据库");

            //6.设置监控上下文
            MonitorContextHolder.setContext(
                    MonitorContext.builder()
                            .userId(loginUser.getId().toString())
                            .appId(appId.toString())
                            .build()
            );
            System.out.println("已设置监控上下文");
            log.info("已设置监控上下文");

            //7.调用AI来流式修改代码（使用专门的修改逻辑）
            System.out.println("开始调用AI修改代码");
            log.info("开始调用AI修改代码");
            Flux<String> codeStream = aiCodeGeneratorFacade.modifyAndSaveCodeStream(message, codeGenTypeEnum, appId);
            System.out.println("AI代码修改服务调用成功");
            log.info("AI代码修改服务调用成功");

            //8.收集 AI 的流式响应到，然后保存以后记录到历史对话中
            System.out.println("开始处理 AI 响应流");
            log.info("开始处理 AI 响应流");
            return streamHandlerExecutor.doExecute(codeStream, chatHistoryService, appId, loginUser, codeGenTypeEnum)
                    .doFinally(signalType -> {
                        MonitorContextHolder.clearContext();//响应结束的时候进行清理
                        System.out.println("代码修改请求处理完成");
                        log.info("代码修改请求处理完成");
                        
                        // 代码修改完成后，自动部署到 deploy 目录
                        if ("html".equals(codeGenType)) {
                            try {
                                System.out.println("代码修改完成，开始自动部署...");
                                log.info("代码修改完成，开始自动部署，appId: {}", appId);
                                
                                // 执行部署逻辑：将 code_output 目录复制到 code_deploy 目录
                                String sourceDirName = codeGenType + "_" + appId;
                                String sourceDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + sourceDirName;
                                String deployDirName = "deploy_" + sourceDirName;
                                String deployDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + deployDirName;
                                
                                File sourceDir = new File(sourceDirPath);
                                File deployDir = new File(deployDirPath);
                                
                                if (sourceDir.exists() && sourceDir.isDirectory()) {
                                    // 创建部署目录（如果不存在）
                                    if (!deployDir.exists()) {
                                        deployDir.mkdirs();
                                        log.info("创建部署目录：{}", deployDirPath);
                                    }
                                    
                                    // 复制文件内容
                                    FileUtil.copyContent(sourceDir, deployDir, true);
                                    log.info("自动部署成功，源目录：{}, 目标目录：{}", sourceDirPath, deployDirPath);
                                    System.out.println("自动部署成功！");
                                } else {
                                    log.warn("源目录不存在，跳过自动部署：{}", sourceDirPath);
                                }
                            } catch (Exception e) {
                                log.error("自动部署失败：{}", e.getMessage(), e);
                                System.out.println("自动部署失败：" + e.getMessage());
                            }
                        }
                    });
        } catch (Exception e) {
            System.out.println("代码修改失败: " + e.getMessage());
            e.printStackTrace();
            log.error("代码修改失败: {}", e.getMessage(), e);
            return Flux.error(e);
        }
    }

    @Override
    public String deployApp(Long appId, User loginUser){//部署应用

        //1.首先还是得做参数验证：验证部署的应用 id 和用户是否登陆
        ThrowUtils.throwIf(appId == null || appId <= 0 ,ErrorCode.PARAMS_ERROR,"应用 ID 错误");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR,"用户未登陆");

        // 添加调试日志
        System.out.println("部署应用，appId: " + appId);

        //2.然后是实体验证：验证应用是否存在和用户是否有权限
        App app = this.getById(appId);
        ThrowUtils.throwIf(app == null ,ErrorCode.NOT_FOUND_ERROR,"应用不存在");

        System.out.println("应用信息：appName=" + app.getAppName() + ", codeGenType=" + app.getCodeGenType());

        if(!app.getUserId().equals(loginUser.getId())){
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR,"没有权限");

        }

        String deployKey = app.getDeployKey(); //这个 deployKey 是干嘛的

        if(StrUtil.isBlank(deployKey)){

            deployKey = RandomUtil.randomString(6);
        }

        String codeGenType = app.getCodeGenType();
        // 修复目录名拼接逻辑：与 CodeGeneratorNode 保持一致
        // VUE_PROJECT: vue_project_{appId}
        // HTML: html_{appId}
        // MULTI_FILE: multi_file_{appId}
        String sourceDirName;
        if ("vue_project".equals(codeGenType)) {
            sourceDirName = codeGenType + "_" + appId;
        } else {
            // HTML 和 MULTI_FILE 类型：使用简化格式
            sourceDirName = codeGenType + "_" + appId;
        }
        String sourceDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + sourceDirName;

        System.out.println("检查代码目录：" + sourceDirPath);

        // 检查应用的路径是否存在：生成了应用才有路径的可能
        File sourceDir = new File(sourceDirPath);
        if(!sourceDir.exists() || !sourceDir.isDirectory()){
            throw new BusinessException(ErrorCode.SYSTEM_ERROR,"应用代码路径不存在，请先生成应用");
        }

        //Vue 项目得做特殊处理：需要在路径中提前构建项目
        CodeGenTypeEnum codeGenTypeEnum = CodeGenTypeEnum.getEnumByValue(codeGenType);
        if(codeGenTypeEnum == CodeGenTypeEnum.VUE_PROJECT){
            // 修复 vite.config.js，添加 base 配置以确保资源路径正确
            File viteConfigFile = new File(sourceDirPath, "vite.config.js");
            if (viteConfigFile.exists()) {
                try {
                    String viteConfigContent = FileUtil.readUtf8String(viteConfigFile);
                    // 检查是否已有 base 配置
                    if (!viteConfigContent.contains("base:") && !viteConfigContent.contains("base:")) {
                        // 添加 base: './' 配置
                        viteConfigContent = viteConfigContent.replace(
                            "export default defineConfig({",
                            "export default defineConfig({\n  base: './',"
                        );
                        viteConfigContent = viteConfigContent.replace(
                            "plugins: [vue()],",
                            "base: './',\n  plugins: [vue()],"
                        );
                        FileUtil.writeUtf8String(viteConfigContent, viteConfigFile);
                        log.info("自动修复 vite.config.js，添加 base 配置：{}", sourceDirPath);
                    }
                } catch (Exception e) {
                    log.warn("修复 vite.config.js 失败，使用原始配置：{}", e.getMessage());
                }
            }

            boolean buildSuccess = vueProjectBuilder.buildProject(sourceDirPath);
            ThrowUtils.throwIf(!buildSuccess,ErrorCode.SYSTEM_ERROR,"Vue 项目构建失败，请重试");

            // 检查是否有dist目录
            File disDir = new File(sourceDirPath,"dist");
            if(disDir.exists() && disDir.isDirectory()){
                sourceDir = disDir;//如果成功则得到了Vue项目的路径，接下来可以准备复制了
            }
            // 如果没有dist目录，说明是简单的HTML文件，直接使用源目录
        }

        String deployDirPath = AppConstant.CODE_DEPLOY_ROOT_DIR + File.separator + sourceDirName;//准备好部署路径
        try{
            // 先删除部署目录，确保完全覆盖
            File deployDir = new File(deployDirPath);
            if (deployDir.exists()) {
                FileUtil.del(deployDir);
                log.info("删除旧部署目录成功: {}", deployDirPath);
            }
            // 重新创建部署目录
            deployDir.mkdirs();
            // 复制文件
            FileUtil.copyContent(sourceDir, deployDir, true);//将源目录中的文件复制到部署目录中
            log.info("文件复制成功，源目录: {}, 目标目录: {}", sourceDir.getAbsolutePath(), deployDirPath);

        }catch(Exception e){
            log.error("应用部署失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR,"应用部署失败" + e.getMessage());
        }

        //部署以后就更新应用的部署信息
        App updateApp = new App();
        updateApp.setId(appId);
        updateApp.setDeployKey(deployKey);
        updateApp.setDeployedTime(LocalDateTime.now());
        boolean updateResult = this.updateById(updateApp);
        ThrowUtils.throwIf(!updateResult,ErrorCode.OPERATION_ERROR,"更新应用部署信息失败");

        //然后构建访问应用的URL，添加随机参数防止缓存
        String randomParam = String.valueOf(System.currentTimeMillis());
        String appDeployUrl = String.format("%s/api/deploy/%s_%s/index.html?t=%s",deployHost,codeGenType,appId,randomParam);
        generateAppScreenShotAsync(appId,appDeployUrl);
        return appDeployUrl;

    }

    @Override
    public void generateAppScreenShotAsync(Long appId, String appUrl){

        Thread.startVirtualThread(() -> {

            String screenshotUrl = screenshotService.generateAndUploadScreenshot(appUrl);

            App updateApp = new App();
            updateApp.setId(appId);
            updateApp.setCover(screenshotUrl);
            boolean updated = this.updateById(updateApp);
            ThrowUtils.throwIf(!updated,ErrorCode.OPERATION_ERROR,"更新应用封面字段失败");
        });
    }

    @Override
    public boolean removeById(Serializable id){//删除应用时也要关联删除历史对话记录

        if(id == null){

            return false;
        }

        long appId = Long.parseLong(id.toString());
        if(appId <= 0){

            return false;
        }

        try{

            chatHistoryService.deleteByAppId(appId);
        }catch(Exception e){
            log.error("删除应用关联的对话历史失败:{}",e.getMessage(),e);
        }

        return super.removeById(id);
    }

    @Override
    public long createApp(AppAddRequest appAddRequest, User loginUser){

        String initPrompt = appAddRequest.getInitPrompt();
        ThrowUtils.throwIf(StrUtil.isBlank(initPrompt),ErrorCode.PARAMS_ERROR,"初始化Prompt不可以为空");

        App app = new App();
        // 手动设置appName，确保正确赋值
        String appName = appAddRequest.getAppName();
        app.setAppName(appName);
        app.setInitPrompt(initPrompt);
        app.setUserId(loginUser.getId());
        // 如果没有提供应用名称，使用初始需求的前12个字符作为应用名称
        if (StrUtil.isBlank(appName)) {
            app.setAppName(initPrompt.substring(0,Math.min(initPrompt.length(),12)));
        }

        // 使用AI决策路由来选择代码生成类型；若AI服务暂时不可用，则本地降级
        CodeGenTypeEnum selectedCodeGenTypeEnum;
        try {
            AiCodeGenTypeRoutingService routingService = aiCodeGenTypeRoutingServiceFactory.createAiCodeGenTypeRoutingService();
            selectedCodeGenTypeEnum = routingService.routeCodeGenType(initPrompt);
            if (selectedCodeGenTypeEnum == null) {
                selectedCodeGenTypeEnum = fallbackCodeGenType(initPrompt);
                log.warn("AI路由返回空结果，使用降级类型: {}", selectedCodeGenTypeEnum.getValue());
            }
        } catch (Exception e) {
            selectedCodeGenTypeEnum = fallbackCodeGenType(initPrompt);
            log.warn("AI路由服务不可用，使用降级类型: {}, reason={}", selectedCodeGenTypeEnum.getValue(), e.getMessage());
        }
        app.setCodeGenType(selectedCodeGenTypeEnum.getValue());

        boolean result = this.save(app);
        ThrowUtils.throwIf(!result,ErrorCode.OPERATION_ERROR);
        aiCodeGeneratorServiceFactory.prewarmByType(String.valueOf(app.getId()), selectedCodeGenTypeEnum);
        log.info("应用构建成功,ID:{},类型:{}",app.getId(),selectedCodeGenTypeEnum.getValue());
        return app.getId();

    }

    /**
     * 创建应用时的本地降级路由：
     * - 包含 Vue 关键词时优先选择 Vue 项目
     * - 默认返回 HTML，保证创建应用不受外部模型可用性影响
     */
    private CodeGenTypeEnum fallbackCodeGenType(String initPrompt) {
        String prompt = StrUtil.blankToDefault(initPrompt, "").toLowerCase();
        if (prompt.contains("vue")) {
            return CodeGenTypeEnum.VUE_PROJECT;
        }
        return CodeGenTypeEnum.HTML;
    }

    @Override
    public AppVO getAppVO(App app) {
        if (app == null) {
            return null;
        }
        AppVO appVO = new AppVO();
        BeanUtil.copyProperties(app, appVO);
        // 关联查询用户信息
        Long userId = app.getUserId();
        if (userId != null) {
            User user = userService.getById(userId);
            UserVO userVO = userService.getUserVO(user);
            appVO.setUser(userVO);
        }
        return appVO;
    }

    @Override
    public List<AppVO> getAppVOList(List<App> appList) {
        if (appList == null) {
            return new ArrayList<>();
        }
        return appList.stream()
                .map(this::getAppVO)
                .collect(Collectors.toList());
    }

    @Override
    public com.mybatisflex.core.query.QueryWrapper getQueryWrapper(com.wc.aicoder.model.dto.app.AppQueryRequest appQueryRequest) {
        if (appQueryRequest == null) {
            return com.mybatisflex.core.query.QueryWrapper.create();
        }
        return com.mybatisflex.core.query.QueryWrapper.create()
                .eq("id", appQueryRequest.getId())
                .eq("userId", appQueryRequest.getUserId())
                .like("appName", appQueryRequest.getAppName())
                .like("codeGenType", appQueryRequest.getCodeGenType());
    }

    @Override
    public String getAppCode(Long appId) {
        // 1. 查询应用信息
        App app = this.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");

        // 2. 构建代码目录路径
        String codeGenType = app.getCodeGenType();
        String sourceDirName = codeGenType + "_project_" + appId;
        String sourceDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + sourceDirName;

        // 3. 检查目录是否存在
        File sourceDir = new File(sourceDirPath);
        if (!sourceDir.exists() || !sourceDir.isDirectory()) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "应用代码路径不存在，请先生成应用");
        }

        // 4. 读取所有文件内容
        StringBuilder codeBuilder = new StringBuilder();
        readDirectory(sourceDir, codeBuilder, sourceDirPath);

        return codeBuilder.toString();
    }

    /**
     * 递归读取目录中的所有文件内容
     */
    private void readDirectory(File directory, StringBuilder codeBuilder, String basePath) {
        File[] files = directory.listFiles();
        if (files == null) {
            return;
        }

        for (File file : files) {
            if (file.isDirectory()) {
                // 递归读取子目录
                readDirectory(file, codeBuilder, basePath);
            } else {
                // 读取文件内容
                try {
                    String relativePath = file.getAbsolutePath().substring(basePath.length());
                    codeBuilder.append("// 文件: " + relativePath).append("\n");
                    codeBuilder.append(FileUtil.readString(file, "UTF-8")).append("\n\n");
                } catch (Exception e) {
                    log.error("读取文件失败: {}", e.getMessage(), e);
                    codeBuilder.append("// 读取文件失败: " + file.getName()).append("\n\n");
                }
            }
        }
    }
}
