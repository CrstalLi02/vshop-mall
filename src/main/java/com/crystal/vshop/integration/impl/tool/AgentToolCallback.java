package com.crystal.vshop.integration.impl.tool;

import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.service.agent.tool.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

/**
 * 业务工具 → Spring AI 工具回调适配器
 * 将 domain 的 AgentTool SPI 桥接为 Spring AI ToolCallback 协议
 */
public class AgentToolCallback implements ToolCallback {

    private final AbstractAgentTool agentTool;

    public AgentToolCallback(AbstractAgentTool agentTool) {
        this.agentTool = agentTool;
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return ToolDefinition.builder()
                .name(agentTool.name())
                .description(agentTool.description())
                .inputSchema(agentTool.inputSchema().toJson())
                .build();
    }

    @Override
    public String call(String toolInput) {
        try {
            return agentTool.execute(toolInput, (ToolContext) null);
        } catch (Exception e) {
            // 异常也是观察：转为文本交回模型
            return "工具执行异常: " + e.getMessage();
        }
    }

}
