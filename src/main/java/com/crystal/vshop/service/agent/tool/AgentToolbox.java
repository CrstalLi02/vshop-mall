package com.crystal.vshop.service.agent.tool;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Agent 工具箱（工具注册中心 + 场景放行裁决）
 * <p>
 * Spring 构造器注入自动收集容器中所有 AgentTool 实现（bean 名为 key）。
 * "执行权在宿主"：工具执行由工具箱统一调度，模型只能通过名称+入参间接使用；
 * "异常也是观察"：工具执行异常不中断 Loop，而是转为观察结果文本回传给模型。
 * <p>
 * 场景放行：开放给模型的工具清单由 {@link AgentToolsProperties}（yml）按场景裁决——
 * {@link #listTools(String)} 只返回场景内工具；{@link #execute} 对每次调用做白名单复核，
 * 防止模型路由到当前场景未开放的工具。
 */
@Slf4j
@Component
public class AgentToolbox {

    private final Map<String, AbstractAgentTool> toolGroup;
    private final AgentToolsProperties toolsProperties;

    public AgentToolbox(Map<String, AbstractAgentTool> toolGroup, AgentToolsProperties toolsProperties) {
        this.toolGroup = toolGroup;
        this.toolsProperties = toolsProperties;
    }

    /**
     * 全量工具清单（运维观测用；开放给模型请用 {@link #listTools(String)}）
     */
    public List<AbstractAgentTool> listTools() {
        return new ArrayList<>(toolGroup.values());
    }

    /**
     * 场景工具清单：yml 配置的场景工具名 ∩ 容器中实际存在的工具 bean；
     * 配置了不存在的工具名记 warn 跳过（配置先行、实现后补的容错）
     */
    public List<AbstractAgentTool> listTools(String scenario) {
        List<AbstractAgentTool> tools = new ArrayList<>();
        for (String name : configuredToolNames(scenario)) {
            AbstractAgentTool tool = toolGroup.get(name);
            if (null == tool) {
                log.warn("场景工具配置了不存在的工具名，跳过. scenario={} tool={}", scenario, name);
                continue;
            }
            tools.add(tool);
        }
        return tools;
    }

    /**
     * 场景解析：请求指定且已配置用请求值，否则默认场景
     */
    public String resolveScenario(String requested) {
        return toolsProperties.resolveScenario(requested);
    }

    /**
     * 按名称执行工具：先做场景白名单复核，再交工具执行；任何异常都转为观察结果文本
     */
    public String execute(String toolName, String arguments, ToolContext context) {
        AbstractAgentTool tool = toolGroup.get(toolName);
        if (null == tool) {
            return "工具不存在: " + toolName + "，可用工具: " + toolGroup.keySet();
        }
        // 场景白名单复核（context 为空的旧链路兼容：不校验）
        if (null != context && !toolsProperties.isToolAllowed(context.getScenario(), toolName)) {
            log.warn("工具调用被场景白名单拦截. scenario={} tool={}", context.getScenario(), toolName);
            return "工具不可用: " + toolName + "（当前场景 " + context.getScenario() + " 未开放该工具）";
        }
        try {
            return tool.execute(arguments, context);
        } catch (Exception e) {
            log.warn("工具执行异常，转为观察结果回传. tool={} args={}", toolName, arguments, e);
            return "工具执行异常: " + e.getMessage();
        }
    }

    /** 读取场景配置的工具名清单（场景不存在返回空表） */
    private List<String> configuredToolNames(String scenario) {
        AgentToolsProperties.ScenarioConfig config = toolsProperties.getScenarios().get(scenario);
        return null == config ? List.of() : config.getTools();
    }

}
