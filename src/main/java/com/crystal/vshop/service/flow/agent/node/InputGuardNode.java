package com.crystal.vshop.service.flow.agent.node;

import com.crystal.vshop.service.flow.agent.AbstractAgentChatFlowSupport;
import com.crystal.vshop.service.flow.agent.factory.DefaultAgentChatFlowFactory;
import com.crystal.vshop.model.agent.ChatRequestEntity;
import com.crystal.vshop.model.agent.ChatResponseEntity;
import com.crystal.vshop.model.agent.InputGuardCommandEntity;
import com.crystal.vshop.service.agent.guard.AgentGuardChainFactory;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 输入护栏节点 —— 调用 domain 护栏责任链（长度/敏感词过滤，违规抛出 AppException）
 */
@Slf4j
@Service("agentChatInputGuardNode")
public class InputGuardNode extends AbstractAgentChatFlowSupport {

    @Resource(name = "agentChatLoadModelConfigNode")
    private LoadModelConfigNode loadModelConfigNode;

    @Override
    protected ChatResponseEntity doApply(ChatRequestEntity requestParameter,
                                         DefaultAgentChatFlowFactory.DynamicContext dynamicContext) throws Exception {
        log.info("Agent 聊天编排 InputGuardNode. 输入长度={}", requestParameter.getInput().length());

        inputGuardChain.apply(new InputGuardCommandEntity(requestParameter.getInput()),
                new AgentGuardChainFactory.InputGuardContext());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<ChatRequestEntity, DefaultAgentChatFlowFactory.DynamicContext, ChatResponseEntity> get(
            ChatRequestEntity requestParameter, DefaultAgentChatFlowFactory.DynamicContext dynamicContext) {
        return loadModelConfigNode;
    }

}
