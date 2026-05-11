package com.wc.aicoder.controller;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.wc.aicoder.annotation.AuthCheck;
import com.wc.aicoder.common.BaseResponse;
import com.wc.aicoder.common.ResultUtils;
import com.wc.aicoder.constant.AppConstant;
import com.wc.aicoder.constant.UserConstant;
import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.exception.ThrowUtils;
import com.wc.aicoder.model.dto.app.AppAddRequest;
import com.wc.aicoder.model.dto.app.AppDeployRequest;
import com.wc.aicoder.model.dto.app.AppQueryRequest;
import com.wc.aicoder.model.dto.app.AppUpdateRequest;
import com.wc.aicoder.model.entity.App;
import com.wc.aicoder.model.entity.User;
import com.wc.aicoder.model.vo.AppVO;
import com.wc.aicoder.ratelimiter.annotation.RateLimit;
import com.wc.aicoder.ratelimiter.enums.RateLimitType;
import com.wc.aicoder.service.AppService;
import com.wc.aicoder.service.ProjectDownloadService;
import com.wc.aicoder.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.io.IOException;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static com.wc.aicoder.common.ResultUtils.success;

@RestController
@RequestMapping("/app")
public class AppController {

    private static final Logger log = LoggerFactory.getLogger(AppController.class);

    @Resource
    private AppService appService;

    @Resource
    private UserService userService;

    @Resource
    private ProjectDownloadService projectDownloadService;

    /*
        正式用户交互接口
     */
    @GetMapping(value = "/chat/gen/code")//用户对话生成应用代码
    @RateLimit(limitType = RateLimitType.USER, rate = 5, rateInterval = 60, message = "AI 对话请求过于频繁，请稍后再试")//先做访问限流
    public SseEmitter chatToGenCode(@RequestParam(required = false) String appId,
                                     @RequestParam(required = false) String message,
                                     HttpServletRequest request
                                     ){

        // 创建SseEmitter，设置超时时间为30分钟
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);

        try {
            // 记录详细的请求参数，用于调试
            log.info("收到代码生成请求，appId: {}, message: '{}', message.length: {}", appId, message, message != null ? message.length() : 0);
            
            // 记录请求的完整URL
            log.info("请求URL: {}", request.getRequestURL().toString());
            
            // 记录请求的查询参数
            log.info("请求查询参数: {}", request.getQueryString());
            
            // 检查参数是否为空
            if (StrUtil.isBlank(appId)) {
                log.error("应用id错误: appId={}", appId);
                emitter.send(SseEmitter.event().data("{\"error\":\"应用id错误\"}"));
                emitter.complete();
                return emitter;
            }
            
            Long appIdLong;
            try {
                appIdLong = Long.parseLong(appId);
            } catch (NumberFormatException e) {
                log.error("应用id格式错误: appId={}", appId, e);
                emitter.send(SseEmitter.event().data("{\"error\":\"应用id格式错误\"}"));
                emitter.complete();
                return emitter;
            }
            
            if (appIdLong <= 0) {
                log.error("应用id错误: appIdLong={}", appIdLong);
                emitter.send(SseEmitter.event().data("{\"error\":\"应用id错误\"}"));
                emitter.complete();
                return emitter;
            }
            
            if (StrUtil.isBlank(message)) {
                log.error("提示词不可以为空: message={}", message);
                emitter.send(SseEmitter.event().data("{\"error\":\"提示词不可以为空\"}"));
                emitter.complete();
                return emitter;
            }
            
            // 获取登录用户
            User loginUser = userService.getLoginUser(request);
            
            log.info("开始处理代码生成请求，appIdLong: {}, message: {}", appIdLong, message);

            // 异步处理代码生成
            new Thread(() -> {
                try {
                    // 调用服务获取代码生成流
                    Flux<String> contentFlux = appService.chatToGenCode(appIdLong, message, loginUser);

                    // 订阅流并发送到 SseEmitter
                    contentFlux.subscribe(
                            chunk -> {
                                try {
                                    // 将纯文本包装成 JSON 格式，方便前端解析
                                    // 使用正确的 JSON 转义
                                    String escapedChunk = chunk
                                        .replace("\\", "\\\\")  // 先转义反斜杠
                                        .replace("\"", "\\\"")  // 转义双引号
                                        .replace("\n", "\\n")   // 转义换行符
                                        .replace("\r", "\\r")   // 转义回车符
                                        .replace("\t", "\\t");  // 转义制表符
                                    String jsonData = "{\"content\":\"" + escapedChunk + "\"}";
                                    emitter.send(SseEmitter.event().data(jsonData));
                                } catch (IOException e) {
                                    log.error("发送 SSE 事件失败：{}", e.getMessage(), e);
                                    emitter.completeWithError(e);
                                }
                            },
                            error -> {
                                try {
                                    log.error("代码生成错误: {}", error.getMessage(), error);
                                    emitter.send(SseEmitter.event().data("代码生成失败: " + error.getMessage()).name("error"));
                                } catch (IOException e) {
                                    log.error("发送错误事件失败: {}", e.getMessage(), e);
                                } finally {
                                    emitter.complete();
                                }
                            },
                            () -> {
                                try {
                                    // 发送完成事件
                                    emitter.send(SseEmitter.event().data("").name("done"));
                                } catch (IOException e) {
                                    log.error("发送完成事件失败: {}", e.getMessage(), e);
                                } finally {
                                    emitter.complete();
                                }
                            }
                    );
                } catch (Exception e) {
                    try {
                        log.error("处理代码生成请求失败: {}", e.getMessage(), e);
                        emitter.send(SseEmitter.event().data("处理失败: " + e.getMessage()).name("error"));
                    } catch (IOException ex) {
                        log.error("发送错误事件失败: {}", ex.getMessage(), ex);
                    } finally {
                        emitter.complete();
                    }
                }
            }).start();

        } catch (Exception e) {
            log.error("初始化SSE处理失败: {}", e.getMessage(), e);
            try {
                emitter.send(SseEmitter.event().data("处理失败: " + e.getMessage()).name("error"));
            } catch (IOException ex) {
                log.error("发送错误事件失败: {}", ex.getMessage(), ex);
            } finally {
                emitter.complete();
            }
        }

        return emitter;
    }

    /**
     * 修改代码API - 用于对现有代码进行局部修改
     * 与chatToGenCode不同，这个API使用专门的修改提示词，引导AI进行局部修改而非重新生成
     */
    @GetMapping(value = "/chat/modify/code")
    @RateLimit(limitType = RateLimitType.USER, rate = 5, rateInterval = 60, message = "AI 修改请求过于频繁，请稍后再试")
    public SseEmitter chatToModifyCode(@RequestParam(required = false) String appId,
                                        @RequestParam(required = false) String message,
                                        HttpServletRequest request
    ) {
        // 创建SseEmitter，设置超时时间为30分钟
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);

        try {
            // 记录详细的请求参数，用于调试
            log.info("收到代码修改请求，appId: {}, message: '{}'", appId, message);

            // 检查参数是否为空
            if (StrUtil.isBlank(appId)) {
                log.error("应用id错误: appId={}", appId);
                emitter.send(SseEmitter.event().data("{\"error\":\"应用id错误\"}"));
                emitter.complete();
                return emitter;
            }

            Long appIdLong;
            try {
                appIdLong = Long.parseLong(appId);
            } catch (NumberFormatException e) {
                log.error("应用id格式错误: appId={}", appId, e);
                emitter.send(SseEmitter.event().data("{\"error\":\"应用id格式错误\"}"));
                emitter.complete();
                return emitter;
            }

            if (appIdLong <= 0) {
                log.error("应用id错误: appIdLong={}", appIdLong);
                emitter.send(SseEmitter.event().data("{\"error\":\"应用id错误\"}"));
                emitter.complete();
                return emitter;
            }

            if (StrUtil.isBlank(message)) {
                log.error("提示词不可以为空: message={}", message);
                emitter.send(SseEmitter.event().data("{\"error\":\"提示词不可以为空\"}"));
                emitter.complete();
                return emitter;
            }

            // 获取登录用户
            User loginUser = userService.getLoginUser(request);

            log.info("开始处理代码修改请求，appIdLong: {}, message: {}", appIdLong, message);

            // 异步处理代码修改
            new Thread(() -> {
                try {
                    // 调用服务获取代码修改流
                    Flux<String> contentFlux = appService.chatToModifyCode(appIdLong, message, loginUser);

                    // 订阅流并发送到 SseEmitter
                    contentFlux.subscribe(
                            chunk -> {
                                try {
                                    // 将纯文本包装成 JSON 格式，方便前端解析
                                    String jsonData = "{\"content\":\"" + chunk.replace("\"", "\\\"") + "\"}";
                                    emitter.send(SseEmitter.event().data(jsonData));
                                } catch (IOException e) {
                                    log.error("发送 SSE 事件失败：{}", e.getMessage(), e);
                                    emitter.completeWithError(e);
                                }
                            },
                            error -> {
                                try {
                                    log.error("代码修改错误: {}", error.getMessage(), error);
                                    emitter.send(SseEmitter.event().data("代码修改失败: " + error.getMessage()).name("error"));
                                } catch (IOException e) {
                                    log.error("发送错误事件失败: {}", e.getMessage(), e);
                                } finally {
                                    emitter.complete();
                                }
                            },
                            () -> {
                                try {
                                    // 发送完成事件
                                    emitter.send(SseEmitter.event().data("").name("done"));
                                } catch (IOException e) {
                                    log.error("发送完成事件失败: {}", e.getMessage(), e);
                                } finally {
                                    emitter.complete();
                                }
                            }
                    );
                } catch (Exception e) {
                    try {
                        log.error("处理代码修改请求失败: {}", e.getMessage(), e);
                        emitter.send(SseEmitter.event().data("处理失败: " + e.getMessage()).name("error"));
                    } catch (IOException ex) {
                        log.error("发送错误事件失败: {}", ex.getMessage(), ex);
                    } finally {
                        emitter.complete();
                    }
                }
            }).start();

        } catch (Exception e) {
            log.error("初始化SSE处理失败: {}", e.getMessage(), e);
            try {
                emitter.send(SseEmitter.event().data("处理失败: " + e.getMessage()).name("error"));
            } catch (IOException ex) {
                log.error("发送错误事件失败: {}", ex.getMessage(), ex);
            } finally {
                emitter.complete();
            }
        }

        return emitter;
    }

    @PostMapping("/deploy")
    public BaseResponse<String> deploy(@RequestBody AppDeployRequest appDeployRequest , HttpServletRequest request){

        ThrowUtils.throwIf(appDeployRequest == null , ErrorCode.PARAMS_ERROR);
        Long appId = appDeployRequest.getAppId();

        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR,"应用ID不能为空");
        User loginUser = userService.getLoginUser(request);
        String deployUrl = appService.deployApp(appId,loginUser);

        return success(deployUrl);
    }

    @GetMapping("/download/{appId}")
    public void downloadAppCode(@PathVariable("appId") Long appId, HttpServletResponse response, HttpServletRequest request){
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR);
        App app = appService.getById(appId);
        ThrowUtils.throwIf(app == null ,ErrorCode.NOT_FOUND_ERROR,"应用不存在");

        User loginUser = userService.getLoginUser(request);
        if( !app.getUserId().equals(loginUser.getId()) ){
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR,"无权限下载该应用代码");
        }

        String codeGenType = app.getCodeGenType();
        String sourceDirName = codeGenType + "_project_" + appId;
        String sourceDirPath = AppConstant.CODE_DEPLOY_ROOT_DIR + File.separator + sourceDirName;

        File sourceDir = new File(sourceDirPath);
        ThrowUtils.throwIf( !sourceDir.exists() || !sourceDir.isDirectory(),
                ErrorCode.NOT_FOUND_ERROR,"应用代码不存在，请先生成代码"
                );
        String downloadFileName = String.valueOf(appId);

        projectDownloadService.downloadProjectAsZip(sourceDirPath,downloadFileName,response);

    }


    @PostMapping("/add")
    public BaseResponse<String> addApp(@RequestBody AppAddRequest appAddRequest , HttpServletRequest request){
        ThrowUtils.throwIf(appAddRequest == null , ErrorCode.PARAMS_ERROR);

        User loginUser = userService.getLoginUser(request);
        Long appId = appService.createApp(appAddRequest,loginUser);
        return success(appId.toString());

    }
    @PostMapping("/update")
    public BaseResponse<Boolean> updateApp(@RequestBody AppUpdateRequest appUpdateRequest , HttpServletRequest request){

        if( appUpdateRequest == null || appUpdateRequest.getId() == null){
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }

        User loginUser = userService.getLoginUser(request);
        long id = appUpdateRequest.getId();

        App oldApp = appService.getById(id);
        ThrowUtils.throwIf(oldApp == null, ErrorCode.NOT_FOUND_ERROR);

        if( !oldApp.getUserId().equals(loginUser.getId()) ){
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        App app = new App();

        app.setId(id);
        app.setAppName(appUpdateRequest.getName());
        app.setEditTime(LocalDateTime.now());

        boolean result = appService.updateById(app);
        ThrowUtils.throwIf( !result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);

    }

    @PostMapping("/admin/list/page/vo")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<AppVO>> listAppVOByPageByAdmin(@RequestBody AppQueryRequest appQueryRequest){

        ThrowUtils.throwIf(appQueryRequest == null , ErrorCode.PARAMS_ERROR);
        long pageNum = appQueryRequest.getPageNum();
        long pageSize = appQueryRequest.getPageSize();
        QueryWrapper queryWrapper = new QueryWrapper();
        Page<App> appPage = appService.page(Page.of(pageNum,pageSize),queryWrapper);

        Page<AppVO> appVOPage = new Page<>(pageNum,pageSize,appPage.getTotalPage());
        List<AppVO> appVOList = appService.getAppVOList(appPage.getRecords());
        appVOPage.setRecords(appVOList);
        return ResultUtils.success(appVOPage);
    }

    @GetMapping("/admin/get/vo")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<AppVO> getAppVOById(long id){

        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        App app = appService.getById(id);
        ThrowUtils.throwIf(app == null ,ErrorCode.NOT_FOUND_ERROR);
        return ResultUtils.success(appService.getAppVO(app));
    }

    @GetMapping("/list")
    public BaseResponse<List<AppVO>> listApps(HttpServletRequest request){
        User loginUser = userService.getLoginUser(request);
        List<App> appList = appService.list(new QueryWrapper().eq("userId", loginUser.getId()));
        List<AppVO> appVOList = appService.getAppVOList(appList);
        return ResultUtils.success(appVOList);
    }

    @DeleteMapping("/delete/{appId}")
    public BaseResponse<Boolean> deleteApp(@PathVariable("appId") Long appId, HttpServletRequest request){
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR);
        App app = appService.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");

        User loginUser = userService.getLoginUser(request);
        if (!app.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限删除该应用");
        }

        boolean result = appService.removeById(appId);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);
    }

    @GetMapping("/code/{appId}")
    public BaseResponse<String> getAppCode(@PathVariable("appId") Long appId, HttpServletRequest request){
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR);
        App app = appService.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");

        User loginUser = userService.getLoginUser(request);
        if (!app.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限访问该应用代码");
        }

        String code = appService.getAppCode(appId);
        return ResultUtils.success(code);
    }

    // 测试接口，验证Flux响应式功能
    @GetMapping("/test/flux")
    public Flux<String> testFlux() {
        return Flux.just("Hello", "World", "Flux")
                .delayElements(java.time.Duration.ofSeconds(1))
                .map(s -> "data: " + s + "\n\n");
    }
}
