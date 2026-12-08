package com.crystal.vshop.service.agent.tool.impl;

import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.service.agent.tool.ToolContext;
import com.crystal.vshop.service.agent.tool.ToolInputSchema;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * get_time 工具：获取宿主机当前本地时间（回答日期/时刻/间隔类问题的依据）
 */
@Component("get_time")
public class CurrentTimeAgentTool extends AbstractAgentTool {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss EEEE");

    @Override
    public String name() {
        return "get_time";
    }

    @Override
    public String description() {
        return "获取当前本地时间。需要回答今天日期、几点、时间间隔时调用。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.empty();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        return LocalDateTime.now().format(FORMATTER);
    }

}
