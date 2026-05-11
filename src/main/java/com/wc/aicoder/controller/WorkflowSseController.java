package com.wc.aicoder.controller;

import com.wc.aicoder.langgraph4j.CodeGenWorkflow;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.net.HttpURLConnection;
import java.net.URI;
import java.time.Duration;

/*
    SSE工作流控制器：演示LangGraph4j工作流流式输出功能
 */
@RestController
@RequestMapping("/workflow")
@Slf4j
public class WorkflowSseController {
    private static final String OLLAMA_HEALTH_URL = "http://127.0.0.1:11434/api/tags";

    /*
        同步执行工作流
     */
    @PostMapping("/execute")
    public WorkflowContext executeWorkflow(@RequestParam String prompt,
                                           @RequestParam(required = false) Long appId) {
        ensureOllamaReady();
        log.info("收到同步工作流执行请求, prompt: {}, appId: {}", prompt, appId);
        return new CodeGenWorkflow().executeWorkflow(prompt, appId);
    }
    /*
        Flux 流式执行工作流 Reactor流式响应
     */
    @GetMapping(value = "/execute-flux",produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> executeWorkflowFlux(@RequestParam String prompt,
                                            @RequestParam(required = false) Long appId) {
        if (!isOllamaReady()) { //Ollama健康检查
            return Flux.just("event: workflow_error\ndata: {\"error\":\"OLLAMA_UNAVAILABLE\",\"message\":\"AI 服务暂不可用，请稍后重试\"}\n\n");
        }
        log.info("收到工作流执行请求, prompt: {}, appId: {}", prompt, appId);
        return new CodeGenWorkflow().executeWorkflowWithFlux(prompt, appId);
    }

    /*
        SSE流式执行工作流 传统SSE，更加通用
     */
    @GetMapping(value = "/execute-sse",produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    //SSEEmitter是Spring MVC的原生支持
    public SseEmitter executeWorkflowWithSse(@RequestParam String prompt,
                                             @RequestParam(required = false) Long appId) {
        if (!isOllamaReady()) {
            SseEmitter emitter = new SseEmitter(60_000L);
            try {
                emitter.send(SseEmitter.event()
                        .name("workflow_error")
                        .data("{\"error\":\"OLLAMA_UNAVAILABLE\",\"message\":\"AI 服务暂不可用，请稍后重试\"}"));
            } catch (Exception ignored) {
            } finally {
                emitter.complete();
            }
            return emitter;
        }
        log.info("收到SSE工作流执行请求, prompt: {}, appId: {}", prompt, appId);
        return new CodeGenWorkflow().executeWorkflowWithSse(prompt, appId);
    }

    private void ensureOllamaReady() {
        if (!isOllamaReady()) {
            throw new IllegalStateException("AI 服务暂不可用，请稍后重试");
        }
    }

    private boolean isOllamaReady() {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) URI.create(OLLAMA_HEALTH_URL).toURL().openConnection();
            connection.setConnectTimeout((int) Duration.ofSeconds(2).toMillis());
            connection.setReadTimeout((int) Duration.ofSeconds(3).toMillis());
            connection.setRequestMethod("GET");
            int code = connection.getResponseCode();
            return code >= 200 && code < 300;
        } catch (Exception e) {
            log.warn("Ollama 健康检查失败: {}", e.getMessage());
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
