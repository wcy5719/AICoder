package com.wc.aicoder.langgraph4j.demo;


import org.bsc.langgraph4j.state.AgentState;
import org.bsc.langgraph4j.state.Channel;
import org.bsc.langgraph4j.state.Channels;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/*
    定义一个简单的工作流的状态点：也就是流程中信息流动的容器
 */
public class SimpleState extends AgentState {

    public static final String MESSAGE_KEY = "message";//state有一个基础的原始信息

    public static final Map<String, Channel<?>> SCHEMA = Map.of( //核心方法，用于制定书写state的规则

            MESSAGE_KEY, Channels.appender(ArrayList::new)//会不断添加工作流程到这里
    );

    public SimpleState(Map<String,Object> initDate) {//
        super(initDate); //传递给下一个节点（工作流程）的时候，会自动得到之前全部的数据
    }


    public List<String> message(){//输出state中保存的所有值

        return this.<List<String>>value("message")
                .orElse(List.of());
    }
}
