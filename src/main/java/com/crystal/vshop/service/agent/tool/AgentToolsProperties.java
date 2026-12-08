package com.crystal.vshop.service.agent.tool;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Agent 工具配置（yml 驱动的场景 → 工具清单）
 * <p>
 * 工具以 Spring Bean 形式常驻（bean 名 = 工具名），但开放给模型的能力由本配置裁决：
 * 场景决定工具子集，工具箱据此过滤与放行，实现"新增工具 = 新增工具类 + yml 一行配置"。
 * <pre>
 * agent:
 *   tools:
 *     default-scenario: customer_service
 *     scenarios:
 *       coding:
 *         desc: 开发者编码助手
 *         tools: [fs_read, fs_write, run_command]
 *       customer_service:
 *         desc: 电商智能客服
 *         tools: [query_order, query_my_coupons, get_time]
 * </pre>
 */
@Data
@Component
@ConfigurationProperties(prefix = "agent.tools")
public class AgentToolsProperties {

    /** 默认场景（请求未指定 scenario 时使用） */
    private String defaultScenario = "customer_service";

    /** 场景 → 开放工具清单 */
    private Map<String, ScenarioConfig> scenarios = new LinkedHashMap<>();

    /**
     * 场景配置项：描述 + 工具名清单
     */
    @Data
    public static class ScenarioConfig {

        /** 场景描述（运维可读） */
        private String desc;

        /** 本场景开放的工具名清单（bean 名） */
        private List<String> tools = new ArrayList<>();

    }

    /**
     * 场景解析：请求指定且已配置则用请求值，否则回落默认场景；完全未配置场景表时返回 null（放行全部，兼容）
     */
    public String resolveScenario(String requested) {
        if (null == requested || requested.isBlank() || !scenarios.containsKey(requested)) {
            return defaultScenario;
        }
        return requested;
    }

    /**
     * 场景白名单判定：场景未配置（或配置了空清单）视为"不限制"；配置了清单则严格按清单放行
     */
    public boolean isToolAllowed(String scenario, String toolName) {
        ScenarioConfig config = scenarios.get(scenario);
        if (null == config || config.getTools().isEmpty()) {
            return true;
        }
        return config.getTools().contains(toolName);
    }

}
