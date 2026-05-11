package com.wc.aicoder.langgraph4j.node;

import com.wc.aicoder.core.builder.VueProjectBuilder;
import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import com.wc.aicoder.utils.SpringContextUtil;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;

import java.io.File;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
public class ProjectBuilderNode { //Vue项目构建节点

    public static AsyncNodeAction<MessagesState<String>> create(){

        return node_async(state ->{

            WorkflowContext context = WorkflowContext.getContext(state); //还是先获取到工作流的上下文
            log.info("执行节点：项目构建");

            String generatedcodeDir = context.getGeneratedCodeDir();//对于项目构建来说只需要获取到项目的目录和代码生成类型即可
            CodeGenTypeEnum generationType = context.getCodeGenType();

            String buildResultDir;//先提前准备好原料再说,这个原料最终会变成结果输出给工作流数据

            try{
                if (CodeGenTypeEnum.VUE_PROJECT.equals(generationType)) {
                    VueProjectBuilder projectBuilder = SpringContextUtil.getBean(VueProjectBuilder.class);

                    boolean buildSuccess = projectBuilder.buildProject(generatedcodeDir);
                    if(buildSuccess){//如果是Vue项目

                        buildResultDir = generatedcodeDir + File.separator + "dist";//那么重新写一下目录的名字
                        log.info("Vue 项目构建成功,dist目录：{}",buildResultDir);
                    }else{

                        throw new BusinessException(ErrorCode.SYSTEM_ERROR,"Vue项目构建失败");
                    }
                } else {
                    // 对于非Vue项目，直接返回生成的目录
                    buildResultDir = generatedcodeDir;
                    log.info("非Vue项目，跳过构建步骤，使用原始目录：{}",buildResultDir);
                }
            }catch(Exception e){

                log.error("项目构建异常:{}",e.getMessage());
                context.setErrorMessage("项目构建失败: " + e.getMessage());
                throw new RuntimeException("项目构建失败: " + e.getMessage(), e);
            }

            context.setCurrentStep("项目构建");//工作内容的步骤，实际上就是说一下这个节点是干嘛的
            context.setBuildResultDir(buildResultDir);//完成节点以后将结果保存到工作流中的路径
            log.info("项目构建完成，最终目录：{}",buildResultDir);

            return WorkflowContext.saveContext(context);
        });
    }
}
