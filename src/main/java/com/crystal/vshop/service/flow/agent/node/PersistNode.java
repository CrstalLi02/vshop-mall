package com.crystal.vshop.service.flow.agent.node;

import com.crystal.vshop.service.flow.agent.AbstractAgentChatFlowSupport;
import com.crystal.vshop.service.flow.agent.factory.DefaultAgentChatFlowFactory;
import com.crystal.vshop.model.agent.ChatRequestEntity;
import com.crystal.vshop.model.agent.ChatResponseEntity;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

/**
 * 持久化节点（结束节点）—— 最终回复非空校验 → 持久化本轮问答 → 返回响应
 */
@Slf4j
@Service("agentChatPersistNode")
public class PersistNode extends AbstractAgentChatFlowSupport {

    @Override
    protected ChatResponseEntity doApply(ChatRequestEntity requestParameter,
                                         DefaultAgentChatFlowFactory.DynamicContext dynamicContext) throws Exception {
        ChatResponseEntity result = dynamicContext.getResult();
        if (StringUtils.isBlank(result.getContent())) {
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "模型返回内容为空");
        }

        agentSessionService.persist(dynamicContext.getSession(), requestParameter.getInput(), result);

        // 结束节点：直接返回最终响应（get() 返回 defaultStrategyHandler）
        return ChatResponseEntity.builder()
                .sessionId(dynamicContext.getSession().getSessionId())
                .content(result.getContent())
                .modelName(result.getModelName())
                .totalTokens(result.getTotalTokens())
                .rounds(result.getRounds())
                .build();
    }

    @Override
    public StrategyHandler<ChatRequestEntity, DefaultAgentChatFlowFactory.DynamicContext, ChatResponseEntity> get(
            ChatRequestEntity requestParameter, DefaultAgentChatFlowFactory.DynamicContext dynamicContext) {
        return defaultStrategyHandler;
    }

}
