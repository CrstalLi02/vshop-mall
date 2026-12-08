package com.crystal.vshop.service.flow.agent.node;

import com.crystal.vshop.service.flow.agent.AbstractAgentChatFlowSupport;
import com.crystal.vshop.service.flow.agent.factory.DefaultAgentChatFlowFactory;
import com.crystal.vshop.model.agent.ChatRequestEntity;
import com.crystal.vshop.model.agent.ChatResponseEntity;
import com.crystal.vshop.model.agent.ModelInvokeEntity;
import com.crystal.vshop.service.agent.tool.ToolContext;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Agent Loop 节点 —— 组装模型调用对象（配置 + 系统提示词 + 上下文 + 工具清单），
 * 驱动模型-工具循环；流式请求（上下文携带 onDelta）经 Port 增量外推
 */
@Slf4j
@Service("agentChatAgentLoopNode")
public class AgentLoopNode extends AbstractAgentChatFlowSupport {

    @Resource(name = "agentChatPersistNode")
    private PersistNode persistNode;

    @Override
    protected ChatResponseEntity doApply(ChatRequestEntity requestParameter,
                                         DefaultAgentChatFlowFactory.DynamicContext dynamicContext) throws Exception {
        // 场景裁决 + 执行上下文下发：userId 来自请求登录态，scenario 经 yml 配置解析
        String scenario = agentToolbox.resolveScenario(requestParameter.getScenario());
        ToolContext toolContext = ToolContext.builder()
                .userId(requestParameter.getUserId())
                .scenario(scenario)
                .onCard(dynamicContext.getOnCard())
                .build();
        log.info("Agent Loop 场景裁决. userId={} scenario={}", requestParameter.getUserId(), scenario);

        ModelInvokeEntity invoke = ModelInvokeEntity.builder()
                .modelConfig(dynamicContext.getModelConfig())
                .systemPrompt(systemPrompt)
                .messages(dynamicContext.getContextMessages())
                .tools(agentToolbox.listTools(scenario))
                .build();

        dynamicContext.setResult(agentLoopService.run(invoke, toolContext, dynamicContext.getOnDelta()));

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<ChatRequestEntity, DefaultAgentChatFlowFactory.DynamicContext, ChatResponseEntity> get(
            ChatRequestEntity requestParameter, DefaultAgentChatFlowFactory.DynamicContext dynamicContext) {
        return persistNode;
    }

}
