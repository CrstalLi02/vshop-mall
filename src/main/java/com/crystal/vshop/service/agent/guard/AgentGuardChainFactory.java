package com.crystal.vshop.service.agent.guard;

import cn.bugstack.wrench.design.framework.link.model2.DynamicContext;
import cn.bugstack.wrench.design.framework.link.model2.LinkArmory;
import cn.bugstack.wrench.design.framework.link.model2.chain.BusinessLinkedList;
import com.crystal.vshop.model.agent.InputGuardCommandEntity;
import com.crystal.vshop.service.agent.guard.filter.InputLengthGuardFilter;
import com.crystal.vshop.service.agent.guard.filter.SensitiveWordGuardFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Agent 护栏链工厂（wrench LinkArmory 装配）
 * 规则可插拔：新增护栏 = 新增一个 Filter 节点并注册到装配方法
 */
@Configuration
public class AgentGuardChainFactory {

    @Bean("agentInputGuardChain")
    public BusinessLinkedList<InputGuardCommandEntity, InputGuardContext, Boolean> inputGuardChain(
            InputLengthGuardFilter inputLengthGuardFilter,
            SensitiveWordGuardFilter sensitiveWordGuardFilter) {
        LinkArmory<InputGuardCommandEntity, InputGuardContext, Boolean> linkArmory =
                new LinkArmory<>("Agent 输入护栏链", inputLengthGuardFilter, sensitiveWordGuardFilter);
        return linkArmory.getLogicLink();
    }

    /**
     * 护栏链动态上下文（跨节点传递检查产物）
     */
    public static class InputGuardContext extends DynamicContext {
    }

}
