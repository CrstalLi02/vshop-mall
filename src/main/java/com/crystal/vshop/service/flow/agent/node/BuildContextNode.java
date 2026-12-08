package com.crystal.vshop.service.flow.agent.node;

import com.crystal.vshop.service.flow.agent.AbstractAgentChatFlowSupport;
import com.crystal.vshop.service.flow.agent.factory.DefaultAgentChatFlowFactory;
import com.crystal.vshop.model.agent.AgentSessionEntity;
import com.crystal.vshop.model.agent.ChatRequestEntity;
import com.crystal.vshop.model.agent.ChatResponseEntity;
import com.crystal.vshop.model.agent.MessageEntity;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 会话与上下文节点 —— 会话保障（新建/校验）+ 历史压缩策略路由，产出对话上下文
 */
@Slf4j
@Service("agentChatBuildContextNode")
public class BuildContextNode extends AbstractAgentChatFlowSupport {

    @Resource(name = "agentChatAgentLoopNode")
    private AgentLoopNode agentLoopNode;

    @Override
    protected ChatResponseEntity doApply(ChatRequestEntity requestParameter,
                                         DefaultAgentChatFlowFactory.DynamicContext dynamicContext) throws Exception {
        AgentSessionEntity session = agentSessionService.ensureSession(
                requestParameter, dynamicContext.getModelConfig().getId());
        List<MessageEntity> contextMessages = agentSessionService.buildContext(
                session, requestParameter.getInput(), dynamicContext.getModelConfig());
        dynamicContext.setSession(session);
        dynamicContext.setContextMessages(contextMessages);

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<ChatRequestEntity, DefaultAgentChatFlowFactory.DynamicContext, ChatResponseEntity> get(
            ChatRequestEntity requestParameter, DefaultAgentChatFlowFactory.DynamicContext dynamicContext) {
        return agentLoopNode;
    }

}
