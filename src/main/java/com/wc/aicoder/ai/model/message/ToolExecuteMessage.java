package com.wc.aicoder.ai.model.message;

import dev.langchain4j.service.tool.ToolExecution;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/*
    工具类的执行结果
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper=false)
public class ToolExecuteMessage extends StreamMessage{

    private String id;

    private String name;

    private String arguments;

    private String result;

    public ToolExecuteMessage(ToolExecution toolExecution) { //从依赖包中的类获取响应

        super(StreamMessageTypeEnum.TOOL_EXECUTED.getValue());

        this.id = toolExecution.request().id();
        this.name = toolExecution.request().name();
        this.arguments = toolExecution.request().arguments();
        this.result = toolExecution.result();
    }


}
