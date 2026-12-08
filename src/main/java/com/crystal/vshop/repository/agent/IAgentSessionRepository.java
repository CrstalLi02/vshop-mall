package com.crystal.vshop.repository.agent;

import com.crystal.vshop.model.agent.AgentSessionEntity;
import com.crystal.vshop.model.agent.SessionMessageEntity;

import java.util.List;

/**
 * Agent 会话repository 接口（domain 定义、infrastructure 实现）
 */
public interface IAgentSessionRepository {

    /**
     * 按会话ID查询会话
     */
    AgentSessionEntity queryBySessionId(String sessionId);

    /**
     * 创建会话
     */
    void createSession(AgentSessionEntity session);

    /**
     * 查询会话最近 N 条消息（按 seq 升序返回）
     */
    List<SessionMessageEntity> queryRecentMessages(String sessionId, int limit);

    /**
     * 查询会话当前最大 seq（无消息返回 0）
     */
    int queryMaxSeq(String sessionId);

    /**
     * 追加一条消息
     */
    void appendMessage(SessionMessageEntity message);

}
