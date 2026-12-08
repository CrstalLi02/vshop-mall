package com.crystal.vshop.repository.impl;

import com.crystal.vshop.repository.agent.IAgentSessionRepository;
import com.crystal.vshop.model.agent.AgentSessionEntity;
import com.crystal.vshop.model.agent.SessionMessageEntity;
import com.crystal.vshop.mapper.AgentSessionMapper;
import com.crystal.vshop.mapper.AgentSessionMessageMapper;
import com.crystal.vshop.entity.AgentSessionMessagePO;
import com.crystal.vshop.entity.AgentSessionPO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Agent 会话repository 实现（实现 domain 接口）
 */
@Repository
public class AgentSessionRepository implements IAgentSessionRepository {

    @Resource
    private AgentSessionMapper agentSessionMapper;
    @Resource
    private AgentSessionMessageMapper agentSessionMessageMapper;

    @Override
    public AgentSessionEntity queryBySessionId(String sessionId) {
        AgentSessionPO sessionPO = agentSessionMapper.queryBySessionId(sessionId);
        if (null == sessionPO) {
            return null;
        }
        return AgentSessionEntity.builder()
                .sessionId(sessionPO.getSessionId())
                .userId(sessionPO.getUserId())
                .title(sessionPO.getTitle())
                .modelConfigId(sessionPO.getModelConfigId())
                .build();
    }

    @Override
    public void createSession(AgentSessionEntity session) {
        agentSessionMapper.insert(AgentSessionPO.builder()
                .sessionId(session.getSessionId())
                .userId(session.getUserId())
                .title(session.getTitle())
                .modelConfigId(session.getModelConfigId())
                .status("active")
                .build());
    }

    @Override
    public List<SessionMessageEntity> queryRecentMessages(String sessionId, int limit) {
        List<AgentSessionMessagePO> messagePOS =
                agentSessionMessageMapper.queryRecentBySessionId(sessionId, limit);
        // 取回最近 N 条后按 seq 升序还原时间顺序
        return messagePOS.stream()
                .sorted((a, b) -> Integer.compare(a.getSeq(), b.getSeq()))
                .map(po -> SessionMessageEntity.builder()
                        .sessionId(po.getSessionId())
                        .seq(po.getSeq())
                        .role(po.getRole())
                        .content(po.getContent())
                        .modelName(po.getModelName())
                        .tokens(po.getTokens())
                        .build())
                .toList();
    }

    @Override
    public int queryMaxSeq(String sessionId) {
        Integer maxSeq = agentSessionMessageMapper.queryMaxSeq(sessionId);
        return null == maxSeq ? 0 : maxSeq;
    }

    @Override
    public void appendMessage(SessionMessageEntity message) {
        agentSessionMessageMapper.insert(AgentSessionMessagePO.builder()
                .sessionId(message.getSessionId())
                .seq(message.getSeq())
                .role(message.getRole())
                .content(message.getContent())
                .modelName(message.getModelName())
                .tokens(message.getTokens())
                .build());
    }

}
