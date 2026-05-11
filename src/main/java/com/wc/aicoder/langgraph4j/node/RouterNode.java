package com.wc.aicoder.langgraph4j.node;

import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.wc.aicoder.ai.aiservice.AiCodeGeneratorServiceFactory;
import com.wc.aicoder.ai.aiservice.AiCodeGenTypeRoutingService;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import com.wc.aicoder.service.AppService;
import com.wc.aicoder.model.entity.App;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
public class RouterNode {

    public static AsyncNodeAction<MessagesState<String>> create(){

        return node_async(state ->{

            WorkflowContext context = WorkflowContext.getContext(state);
            log.info("执行节点：智能路由");

            String prompt = StrUtil.blankToDefault(context.getOriginalPrompt(), "");
            String promptLower = prompt.toLowerCase();
            CodeGenTypeEnum generationType;
            Long appId = context.getAppId();

            // 关键修复：如果有 appId，先查询应用的实际类型，优先使用应用类型
            if (appId != null) {
                try {
                    AppService appService = SpringUtil.getBean(AppService.class);
                    App app = appService.getById(appId);
                    if (app != null && app.getCodeGenType() != null) {
                        String appType = app.getCodeGenType().toLowerCase();
                        if ("vue_project".equals(appType)) {
                            generationType = CodeGenTypeEnum.VUE_PROJECT;
                            log.info("根据应用类型路由：appId={}, 应用类型={}, 选择 Vue 项目模式", appId, appType);
                            AiCodeGeneratorServiceFactory serviceFactory = SpringUtil.getBean(AiCodeGeneratorServiceFactory.class);
                            serviceFactory.prewarmByType(String.valueOf(appId), generationType);
                            context.setCurrentStep("智能路由");
                            context.setCodeGenType(generationType);
                            return WorkflowContext.saveContext(context);
                        } else if ("html".equals(appType)) {
                            generationType = CodeGenTypeEnum.HTML;
                            log.info("根据应用类型路由：appId={}, 应用类型={}, 选择 HTML 模式", appId, appType);
                            AiCodeGeneratorServiceFactory serviceFactory = SpringUtil.getBean(AiCodeGeneratorServiceFactory.class);
                            serviceFactory.prewarmByType(String.valueOf(appId), generationType);
                            context.setCurrentStep("智能路由");
                            context.setCodeGenType(generationType);
                            return WorkflowContext.saveContext(context);
                        }
                    }
                } catch (Exception e) {
                    log.warn("查询应用类型失败，使用 AI 智能路由：{}", e.getMessage());
                }
            }

            // 显式提到 vue 时优先走 Vue 项目，避免路由模型误判为 HTML。
            if (promptLower.contains("vue")) {
                generationType = CodeGenTypeEnum.VUE_PROJECT;
                log.info("命中本地规则路由：检测到'vue'关键词，选择类型：{} ({})",
                        generationType.getValue(), generationType.getText());
            } else try{

                AiCodeGenTypeRoutingService routingService = SpringUtil.getBean(AiCodeGenTypeRoutingService.class);

                generationType = routingService.routeCodeGenType(context.getOriginalPrompt());

                if (generationType == null) {
                    generationType = CodeGenTypeEnum.HTML;
                    log.warn("AI 智能路由返回空，降级为默认类型：{} ({})",
                            generationType.getValue(), generationType.getText());
                } else {
                    log.info("AI 智能路由完成，选择了类型：{} ({})",
                            generationType.getValue(), generationType.getText());
                }

            }catch (Exception e){

                log.error("AI 智能路由失败，使用默认 HTML 类型:{}",e.getMessage());
                generationType = CodeGenTypeEnum.HTML;
            }

            if (appId != null) {
                AiCodeGeneratorServiceFactory serviceFactory = SpringUtil.getBean(AiCodeGeneratorServiceFactory.class);
                serviceFactory.prewarmByType(String.valueOf(appId), generationType);
            } else {
                log.warn("智能路由后无法预热AI服务：appId为空");
            }

            context.setCurrentStep("智能路由");
            context.setCodeGenType(generationType);
            return WorkflowContext.saveContext(context);
        });
    }
}
