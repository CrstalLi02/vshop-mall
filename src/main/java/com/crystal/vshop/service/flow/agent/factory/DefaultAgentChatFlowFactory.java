package com.crystal.vshop.service.flow.agent.factory;

import com.crystal.vshop.service.flow.agent.node.RootNode;
import com.crystal.vshop.model.agent.AgentSessionEntity;
import com.crystal.vshop.model.agent.AgentCardEntity;
import com.crystal.vshop.model.agent.ChatRequestEntity;
import com.crystal.vshop.model.agent.ChatResponseEntity;
import com.crystal.vshop.model.agent.MessageEntity;
import com.crystal.vshop.model.agent.ModelConfigEntity;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Consumer;

/**
 * Agent 聊天流程流程工厂
 * <p>
 * 提供流程入口（根节点策略处理器）与动态上下文（跨节点传递中间产物）。
 * 流程：RootNode → InputGuardNode → LoadModelConfigNode → BuildContextNode
 *       → AgentLoopNode → PersistNode
 */
@Service
public class DefaultAgentChatFlowFactory {

    @Resource(name = "agentChatRootNode")
    private RootNode rootNode;

    /**
     * 获取流程处理器（根节点）
     */
    public StrategyHandler<ChatRequestEntity, DynamicContext, ChatResponseEntity> strategyHandler() {
        return rootNode;
    }

    /**
     * 动态上下文：承载流程执行中的共享数据
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = false)
    public static class DynamicContext extends cn.bugstack.wrench.design.framework.tree.DynamicContext {

        /** 流式文本增量回调（null = 同步对话） */
        private Consumer<String> onDelta;

        /** 流式导购卡片回调（null = 宿主不消费卡片） */
        private Consumer<AgentCardEntity> onCard;

        /** 装载的模型配置（LoadModelConfigNode 产出） */
        private ModelConfigEntity modelConfig;

        /** 会话（BuildContextNode 产出） */
        private AgentSessionEntity session;

        /** 对话上下文消息（BuildContextNode 产出） */
        private List<MessageEntity> contextMessages;

        /** Agent Loop 结果（AgentLoopNode 产出） */
        private ChatResponseEntity result;

    }

}
