package com.wc.aicoder.langgraph4j.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ImageCollectionPlan implements Serializable { //总的图像生成服务

    private List<ImageSearchTask> contentImageTasks;//内容图片搜索服务

    private List<IllustrationTask> illustrationTasks;//插画图片搜索任务

    private List<DiagramTask> diagramTasks;//架构图生成任务列表

    private List<LogoTask>logoTasks; //logo 生成任务 list


    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ImageSearchTask(String query, String description) implements Serializable {} //内容搜索服务

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IllustrationTask(String query, String description) implements Serializable {} //插画搜索任务

    public record DiagramTask(String mermaidCode,String description) implements Serializable {}//架构图生成任务：这里应该要使用生成大模型了

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LogoTask(String description, String query) implements Serializable {} //Logo 生成任务
}
