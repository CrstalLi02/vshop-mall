package com.crystal.vshop.service.flow.agent;

import com.crystal.vshop.service.flow.IAgentChatFlowService;
import com.crystal.vshop.service.flow.agent.factory.DefaultAgentChatFlowFactory;
import com.crystal.vshop.model.agent.AgentCardEntity;
import com.crystal.vshop.model.agent.ChatRequestEntity;
import com.crystal.vshop.model.agent.ChatResponseEntity;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.function.Consumer;

/**
 * Agent 聊天流程服务（应用层编排入口）
 * <p>
 * 流程流程（护栏 → 装载配置 → 会话上下文 → Agent Loop → 持久化）由
 * 策略树节点编排（参考 ai-mcp-gateway 的 factory + AbstractSupport + node 模式），
 * 本服务只负责：取流程处理器 → 构建动态上下文 → 驱动流程 → 统一异常收口。
 * 同步与流式共用同一条树，差异仅在于上下文是否携带流式增量回调（onDelta）。
 */
@Slf4j
@Service
public class AgentChatFlowService implements IAgentChatFlowService {

    @Resource
    private DefaultAgentChatFlowFactory agentChatFlowFactory;

    @Override
    public ChatResponseEntity chat(ChatRequestEntity requestEntity) {
        return invokeFlow(requestEntity, null, null);
    }

    @Override
    public ChatResponseEntity chatStream(ChatRequestEntity requestEntity, Consumer<String> onDelta,
                                         Consumer<AgentCardEntity> onCard) {
        return invokeFlow(requestEntity, onDelta, onCard);
    }

    /**
     * 驱动编排流程（AppException 原样抛出供 trigger 转码，其余异常统一收口）
     */
    private ChatResponseEntity invokeFlow(ChatRequestEntity requestEntity, Consumer<String> onDelta,
                                          Consumer<AgentCardEntity> onCard) {
        try {
            StrategyHandler<ChatRequestEntity, DefaultAgentChatFlowFactory.DynamicContext, ChatResponseEntity>
                    strategyHandler = agentChatFlowFactory.strategyHandler();
            return strategyHandler.apply(requestEntity,
                    DefaultAgentChatFlowFactory.DynamicContext.builder()
                            .onDelta(onDelta)
                            .onCard(onCard)
                            .build());
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            log.error("Agent 聊天流程编排异常", e);
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "Agent 聊天执行异常");
        }
    }

}
