package com.crystal.vshop.service.agent.session;

import com.crystal.vshop.repository.agent.IAgentSessionRepository;
import com.crystal.vshop.model.agent.AgentSessionEntity;
import com.crystal.vshop.model.agent.ChatRequestEntity;
import com.crystal.vshop.model.agent.ChatResponseEntity;
import com.crystal.vshop.model.agent.MessageEntity;
import com.crystal.vshop.model.agent.ModelConfigEntity;
import com.crystal.vshop.model.agent.SessionMessageEntity;
import com.crystal.vshop.model.agent.vo.MessageRoleEnumVO;
import com.crystal.vshop.service.agent.compact.ICompactionStrategy;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Agent 会话业务服务（纯业务能力，供 flow 层编排节点调用）
 * <p>
 * 职责：会话保障（新建/校验）、对话上下文构建（历史压缩策略路由）、
 * 最终问答持久化。不负责流程编排——流程流程由 flow 层节点编排。
 */
@Slf4j
@Service
public class AgentSessionService {

    private final IAgentSessionRepository sessionRepository;
    private final Map<String, ICompactionStrategy> compactionStrategyMap;

    @Value("${agent.compact.mode:sliding}")
    private String compactMode;

    @Value("${agent.history.window-size:16}")
    private int historyWindowSize;

    /** 会话条带锁（固定 64 把）：同一会话并发请求串行化 seq 分配与写入，防止 seq 重复；固定容量无内存泄漏 */
    private static final Object[] SESSION_STRIPED_LOCKS = initStripedLocks();

    private static Object[] initStripedLocks() {
        Object[] locks = new Object[64];
        for (int i = 0; i < locks.length; i++) {
            locks[i] = new Object();
        }
        return locks;
    }

    public AgentSessionService(IAgentSessionRepository sessionRepository,
                               Map<String, ICompactionStrategy> compactionStrategyMap) {
        this.sessionRepository = sessionRepository;
        this.compactionStrategyMap = compactionStrategyMap;
    }

    /**
     * 会话保障：无 sessionId 则新建会话，有则校验存在性与归属
     * <p>
     * 归属校验保证多用户隔离：sessionId 属于会话隔离边界，不允许跨用户续聊他人会话
     * （统一返回"会话不存在"，避免泄露他人会话的存在性）。
     */
    public AgentSessionEntity ensureSession(ChatRequestEntity request) {
        return ensureSession(request, request.getModelConfigId());
    }

    /**
     * 会话保障（显式模型配置）：新建会话时使用编排层解析出的模型配置 ID
     * （未指定 modelConfigId 的请求经平台共享配置回落解析后传入），保证 agent_session.model_config_id 非空
     */
    public AgentSessionEntity ensureSession(ChatRequestEntity request, Long resolvedModelConfigId) {
        if (StringUtils.isNotBlank(request.getSessionId())) {
            AgentSessionEntity session = sessionRepository.queryBySessionId(request.getSessionId());
            if (null == session
                    || (StringUtils.isNotBlank(request.getUserId())
                        && !Objects.equals(session.getUserId(), request.getUserId()))) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "会话不存在: " + request.getSessionId());
            }
            return session;
        }
        AgentSessionEntity session = AgentSessionEntity.builder()
                .sessionId(UUID.randomUUID().toString().replace("-", ""))
                .userId(request.getUserId())
                .title(StringUtils.abbreviate(request.getInput(), 32))
                .modelConfigId(resolvedModelConfigId)
                .build();
        sessionRepository.createSession(session);
        return session;
    }

    /**
     * 构建上下文：历史 → 压缩（策略路由） → 追加本轮输入
     */
    public List<MessageEntity> buildContext(AgentSessionEntity session, String input, ModelConfigEntity modelConfig) {
        List<SessionMessageEntity> history =
                sessionRepository.queryRecentMessages(session.getSessionId(), historyWindowSize * 2);
        List<MessageEntity> messages = new ArrayList<>(history.size());
        for (SessionMessageEntity message : history) {
            messages.add(MessageEntity.builder()
                    .role(MessageRoleEnumVO.fromCode(message.getRole()))
                    .text(message.getContent())
                    .build());
        }
        if (messages.size() > historyWindowSize) {
            ICompactionStrategy strategy = compactionStrategyMap.get(compactMode);
            if (null == strategy) {
                throw new AppException(ResponseCode.UN_ERROR.getCode(), "未知压缩策略: " + compactMode);
            }
            messages = new ArrayList<>(strategy.compact(messages, modelConfig));
        }
        messages.add(MessageEntity.user(input));
        return messages;
    }

    /**
     * 持久化本轮用户输入与最终回复
     * <p>
     * 并发安全：queryMaxSeq + appendMessage 非原子，同一会话并发请求会产生重复 seq，
     * 因此按会话哈希取条带锁串行化（不同会话大概率不同锁，互不阻塞）；
     * 配合 agent_session_message 表 (session_id, seq) 唯一约束做最终兜底。
     */
    public void persist(AgentSessionEntity session, String userInput, ChatResponseEntity result) {
        Object lock = SESSION_STRIPED_LOCKS[Math.floorMod(session.getSessionId().hashCode(), SESSION_STRIPED_LOCKS.length)];
        synchronized (lock) {
            int seq = sessionRepository.queryMaxSeq(session.getSessionId());
            sessionRepository.appendMessage(SessionMessageEntity.builder()
                    .sessionId(session.getSessionId()).seq(seq + 1)
                    .role(MessageRoleEnumVO.USER.getCode())
                    .content(userInput)
                    .build());
            sessionRepository.appendMessage(SessionMessageEntity.builder()
                    .sessionId(session.getSessionId()).seq(seq + 2)
                    .role(MessageRoleEnumVO.ASSISTANT.getCode())
                    .content(result.getContent())
                    .modelName(result.getModelName())
                    .tokens(result.getTotalTokens())
                    .build());
        }
    }

}
