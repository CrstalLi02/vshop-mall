package com.crystal.vshop.service.flow;

import com.crystal.vshop.model.agent.AgentCardEntity;
import com.crystal.vshop.model.agent.ChatRequestEntity;
import com.crystal.vshop.model.agent.ChatResponseEntity;

import java.util.function.Consumer;

/**
 * Agent 聊天流程服务接口
 */
public interface IAgentChatFlowService {

    /**
     * 单轮 Agent 对话
     */
    ChatResponseEntity chat(ChatRequestEntity requestEntity);

    /**
     * 流式 Agent 对话：文本增量经 onDelta 外推（供 SSE message 事件），
     * 导购卡片经 onCard 外推（供 SSE card 事件），返回值为模型后的完整回复
     */
    ChatResponseEntity chatStream(ChatRequestEntity requestEntity, Consumer<String> onDelta,
                                  Consumer<AgentCardEntity> onCard);

}
