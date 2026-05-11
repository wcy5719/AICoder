package com.wc.aicoder.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.wc.aicoder.model.dto.chathistory.ChatHistoryQueryRequest;
import com.wc.aicoder.model.entity.ChatHistory;
import com.wc.aicoder.model.entity.User;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;

import java.time.LocalDateTime;

public interface ChatHistoryService extends IService<ChatHistory> {

    /*
        添加历史对话：
     */
    boolean addChatMessage(Long appId,String message,String messageType,Long userId);

    /*
        根据id删除历史对话
     */
    boolean deleteByAppId(Long appId);

    //分页查询APP对话记录
    Page<ChatHistory> listAppChatHistoryByPage(Long appId, int pageSize, LocalDateTime lastCreateTime, User loginUser);

    //加载对话历史到内存
    int loadChatHistoryToMemory(Long appId, MessageWindowChatMemory chatMemory,int maxCount);

    //条件查询语句
    QueryWrapper getQueryWrapper(ChatHistoryQueryRequest chatHistoryQueryRequest);

}
