package com.wc.aicoder.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.wc.aicoder.model.dto.app.AppAddRequest;
import com.wc.aicoder.model.dto.app.AppQueryRequest;
import com.wc.aicoder.model.entity.App;
import com.wc.aicoder.model.entity.User;
import com.wc.aicoder.model.vo.AppVO;
import reactor.core.publisher.Flux;

import java.util.List;

/*
    @author是什么注解？
    是声明所有权的注解
 */
public interface AppService extends IService<App> {

    /*
    通过对话生成网站应用：参数为应用的ID，用户提示词和登陆的用户
    appId,message ,loginUser,
     */

    Flux<String> chatToGenCode(Long appId, String message, User loginUser);

    /**
     * 通过对话修改现有代码 - 用于局部修改而非重新生成
     * @param appId 应用ID
     * @param message 用户的修改需求
     * @param loginUser 登录用户
     * @return 流式响应
     */
    Flux<String> chatToModifyCode(Long appId, String message, User loginUser);

    String deployApp(Long appId, User loginUser);

    void generateAppScreenShotAsync(Long appId, String appUrl);

    long createApp(AppAddRequest appAddRequest, User loginUser);

    AppVO getAppVO(App app);

    /*
        创建应用：appAddRequest
        loginUser
     */

    List<AppVO> getAppVOList(List<App> app);

    QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest);

    String getAppCode(Long appId);

} 
