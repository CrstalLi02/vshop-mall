package com.crystal.vshop.service.agent.tool;

/**
 * Agent 工具 SPI（Tool ACI）
 * <p>
 * 业务内只定义工具契约：名称/描述/入参 Schema/执行方法。
 * 抽象骨架下沉公共逻辑（参数解析、异常兜底），具体工具继承本类并以
 * Spring Bean 形式注册（bean 名 = 工具名），由 {@link AgentToolbox}
 * 通过构造器注入 {@code Map<String, AbstractAgentTool>} 自动收集——
 * 新增工具 = 新增一个工具类，无需修改任何注册清单。
 * <p>
 * "执行权在宿主"——工具执行由 AgentToolbox 统一调度，
 * "异常也是观察"——工具异常转为观察文本回传给模型，不中断 Loop。
 */
public abstract class AbstractAgentTool {

    /** 工具名称（模型路由标识，同时作为 Spring bean 名） */
    public abstract String name();

    /** 工具描述（供模型理解何时使用） */
    public abstract String description();

    /**
     * 入参 Schema（对象方式构建，由 {@link ToolInputSchema#toJson()} 统一序列化）
     */
    public abstract ToolInputSchema inputSchema();

    /**
     * 执行工具
     * @param arguments 模型给出的入参 JSON
     * @param context 宿主下发的执行上下文（userId/场景；业务工具以此做数据归属过滤）
     * @return 观察结果文本（实现内应自行将业务异常转为可读观察文本）
     */
    public abstract String execute(String arguments, ToolContext context) throws Exception;

}
