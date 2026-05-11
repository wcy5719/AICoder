package com.wc.aicoder.langgraph4j.demo;


import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import org.bsc.langgraph4j.action.NodeAction;

import java.util.List;
import java.util.Map;

public class GreeterNode implements NodeAction<SimpleState> {

    /*
        一个基础的节点：
        会自动输入一条信息到list中

     */

    @Override
    public Map<String,Object> apply(SimpleState state) {

        System.out.println("GreeterNode executing.Current message" + state);//输出节点内容
        return Map.of(SimpleState.MESSAGE_KEY,"Hello from GreeterNode"); //然后将保存一个信息到state中传递给下一个节点
    }

}

class ResponderNode implements NodeAction<SimpleState> {//下一个节点：用于对上一个节点的state做出响应

    @Override
    public Map<String ,Object> apply(SimpleState state){ //接受上一个节点的内容，然后保存返回给下一个节点

        System.out.println("ResponderNode executing. Current message" + state.message());//输出state的内容
        List<String> currentMessage = state.message();
        if(currentMessage.contains("Hello from GreeterNode!")){//检查state中是否真的保存了上一个节点的信息

            return Map.of(SimpleState.MESSAGE_KEY,"Acknowledged greeting");
        }
        return Map.of(SimpleState.MESSAGE_KEY,"Hello from GreeterNode");
    }
}
