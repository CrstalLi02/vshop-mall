package com.crystal.vshop.service.flow.agent.node;

import com.crystal.vshop.service.flow.agent.AbstractAgentChatFlowSupport;
import com.crystal.vshop.service.flow.agent.factory.DefaultAgentChatFlowFactory;
import com.crystal.vshop.model.agent.ChatRequestEntity;
import com.crystal.vshop.model.agent.ChatResponseEntity;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 根节点 —— Agent 聊天流程流程入口
 */
@Slf4j
@Service("agentChatRootNode")
public class RootNode extends AbstractAgentChatFlowSupport {

    @Resource(name = "agentChatInputGuardNode")
    private InputGuardNode inputGuardNode;

    @Override
    protected ChatResponseEntity doApply(ChatRequestEntity requestParameter,
                                         DefaultAgentChatFlowFactory.DynamicContext dynamicContext) throws Exception {
        try {
            log.info("Agent 聊天编排 RootNode. userId={} sessionId={} modelConfigId={}",
                    requestParameter.getUserId(), requestParameter.getSessionId(), requestParameter.getModelConfigId());
            return router(requestParameter, dynamicContext);
        } catch (Exception e) {
            log.error("Agent 聊天编排 RootNode 异常. request={}", requestParameter, e);
            throw e;
        }
    }

    @Override
    public StrategyHandler<ChatRequestEntity, DefaultAgentChatFlowFactory.DynamicContext, ChatResponseEntity> get(
            ChatRequestEntity requestParameter, DefaultAgentChatFlowFactory.DynamicContext dynamicContext) {
        return inputGuardNode;
    }

}
