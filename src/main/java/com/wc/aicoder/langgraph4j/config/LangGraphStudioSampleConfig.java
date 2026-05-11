//package com.wc.aicoder.langgraph4j.config;
//
//
//import org.bsc.langgraph4j.GraphStateException;
//import org.bsc.langgraph4j.studio.springboot.AbstractLangGraphStudioConfig;
//import org.bsc.langgraph4j.studio.springboot.LangGraphFlow;
//import org.springframework.stereotype.Component;
//
//@Component
//public class LangGraphStudioSampleConfig extends AbstractLangGraphStudioConfig {
//
//    final LangGraphFlow flow;
//
//    public LangGraphStudioSampleConfig() throws GraphStateException {
//
//        var workflow =  new CodeGenWorkflow().createWorkflow().stateGraph;
//
//        this.flow = LangGraphFlow.builder()
//                .title("LangGraph Studio")
//                .stateGraph(workflow)
//                .build();
//    }
//
//    @Override
//    public LangGraphFlow getFlow() {
//        return this.flow;
//    }
//}
