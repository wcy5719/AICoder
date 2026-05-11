package com.wc.aicoder.ai.tools;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 工具执行监听器
 * 用于追踪 AI 工具调用的执行情况
 */
@Slf4j
@Component
public class ToolExecutionListener {

    /**
     * 存储每个 appId 的工具执行记录
     * Map<appId, Set<文件路径>>
     */
    private final Map<String, Set<String>> toolExecutionRecords = new ConcurrentHashMap<>();

    /**
     * 存储每个 appId 的期望生成的文件列表
     * Map<appId, Set<文件路径>>
     */
    private final Map<String, Set<String>> expectedFiles = new ConcurrentHashMap<>();
    
    /**
     * 存储每个 appId 的工具事件流水，便于外层流式通道做可观测性桥接。
     */
    private final Map<String, List<String>> toolEventLogs = new ConcurrentHashMap<>();

    private void appendEvent(String appId, String event) {
        if (appId == null) {
            return;
        }
        toolEventLogs.computeIfAbsent(appId, k -> new CopyOnWriteArrayList<>()).add(event);
    }

    /**
     * 记录工具执行开始
     * @param appId 应用ID
     * @param toolName 工具名称
     * @param filePath 文件路径
     */
    public void recordToolExecutionStart(String appId, String toolName, String filePath) {
        log.info("[工具执行监听] appId={}, 工具={}, 文件={}, 状态=开始执行", appId, toolName, filePath);
        appendEvent(appId, String.format("START %s %s", toolName, filePath));
        
        toolExecutionRecords.computeIfAbsent(appId, k -> new CopyOnWriteArraySet<>());
        
        // 记录执行开始时间
        log.debug("[工具执行监听] 开始时间戳: {}", System.currentTimeMillis());
    }

    /**
     * 记录工具执行成功
     * @param appId 应用ID
     * @param toolName 工具名称
     * @param filePath 文件路径
     */
    public void recordToolExecutionSuccess(String appId, String toolName, String filePath) {
        log.info("[工具执行监听] appId={}, 工具={}, 文件={}, 状态=执行成功", appId, toolName, filePath);
        appendEvent(appId, String.format("SUCCESS %s %s", toolName, filePath));
        
        Set<String> records = toolExecutionRecords.computeIfAbsent(appId, k -> new CopyOnWriteArraySet<>());
        records.add(filePath);
        
        log.info("[工具执行监听] appId={} 当前已生成文件数: {}, 文件列表: {}", 
                appId, records.size(), records);
    }

    /**
     * 记录工具执行失败
     * @param appId 应用ID
     * @param toolName 工具名称
     * @param filePath 文件路径
     * @param error 错误信息
     */
    public void recordToolExecutionFailure(String appId, String toolName, String filePath, String error) {
        log.error("[工具执行监听] appId={}, 工具={}, 文件={}, 状态=执行失败, 错误={}", 
                appId, toolName, filePath, error);
        appendEvent(appId, String.format("FAIL %s %s %s", toolName, filePath, error));
    }

    /**
     * 设置期望生成的文件列表
     * @param appId 应用ID
     * @param files 期望的文件列表
     */
    public void setExpectedFiles(String appId, Set<String> files) {
        log.info("[工具执行监听] appId={} 设置期望生成文件列表: {}", appId, files);
        expectedFiles.put(appId, new CopyOnWriteArraySet<>(files));
    }

    /**
     * 检查是否所有期望的文件都已生成
     * @param appId 应用ID
     * @return 是否全部完成
     */
    public boolean isAllFilesGenerated(String appId) {
        Set<String> expected = expectedFiles.get(appId);
        Set<String> actual = toolExecutionRecords.get(appId);
        
        if (expected == null || expected.isEmpty()) {
            log.warn("[工具执行监听] appId={} 没有设置期望文件列表", appId);
            return false;
        }
        
        if (actual == null || actual.isEmpty()) {
            log.warn("[工具执行监听] appId={} 还没有任何文件生成记录", appId);
            return false;
        }
        
        boolean allGenerated = actual.containsAll(expected);
        
        if (allGenerated) {
            log.info("[工具执行监听] appId={} 所有期望文件已生成完成! 期望={}, 实际={}", 
                    appId, expected.size(), actual.size());
        } else {
            Set<String> missing = new java.util.HashSet<>(expected);
            missing.removeAll(actual);
            log.warn("[工具执行监听] appId={} 还有 {} 个文件未生成: {}", 
                    appId, missing.size(), missing);
        }
        
        return allGenerated;
    }

    /**
     * 获取已生成的文件列表
     * @param appId 应用ID
     * @return 已生成的文件列表
     */
    public Set<String> getGeneratedFiles(String appId) {
        Set<String> files = toolExecutionRecords.get(appId);
        return files != null ? new java.util.HashSet<>(files) : new java.util.HashSet<>();
    }

    /**
     * 获取缺失的文件列表
     * @param appId 应用ID
     * @return 缺失的文件列表
     */
    public Set<String> getMissingFiles(String appId) {
        Set<String> expected = expectedFiles.get(appId);
        Set<String> actual = toolExecutionRecords.get(appId);
        
        if (expected == null) {
            return new java.util.HashSet<>();
        }
        
        Set<String> missing = new java.util.HashSet<>(expected);
        if (actual != null) {
            missing.removeAll(actual);
        }
        
        return missing;
    }

    /**
     * 清除指定 appId 的记录
     * @param appId 应用ID
     */
    public void clearRecords(String appId) {
        log.info("[工具执行监听] 清除 appId={} 的所有记录", appId);
        toolExecutionRecords.remove(appId);
        expectedFiles.remove(appId);
        toolEventLogs.remove(appId);
    }

    /**
     * 获取指定 appId 的工具事件快照。
     */
    public List<String> getEventLogs(String appId) {
        List<String> events = toolEventLogs.get(appId);
        return events != null ? new java.util.ArrayList<>(events) : new java.util.ArrayList<>();
    }

    /**
     * 获取生成统计信息
     * @param appId 应用ID
     * @return 统计信息字符串
     */
    public String getGenerationStats(String appId) {
        Set<String> expected = expectedFiles.get(appId);
        Set<String> actual = toolExecutionRecords.get(appId);
        
        int expectedCount = expected != null ? expected.size() : 0;
        int actualCount = actual != null ? actual.size() : 0;
        int missingCount = expectedCount - actualCount;
        
        return String.format("期望生成: %d, 实际生成: %d, 缺失: %d", 
                expectedCount, actualCount, missingCount);
    }
}
