package com.wc.aicoder.ai.model.message;

import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.service.tool.ToolExecution;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@EqualsAndHashCode(callSuper=false)
@NoArgsConstructor
public class ToolRequestMessage extends StreamMessage{

    private String name;

    private String id;

    private String arguments;

    public ToolRequestMessage(ToolExecutionRequest toolExecutionRequest) {
        super(StreamMessageTypeEnum.TOOL_REQUEST.getValue());
        this.arguments = toolExecutionRequest.arguments();
        this.name = toolExecutionRequest.name();
        this.id = toolExecutionRequest.id();
    }
}
