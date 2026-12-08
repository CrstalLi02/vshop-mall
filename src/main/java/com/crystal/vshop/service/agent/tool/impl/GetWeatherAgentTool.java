package com.crystal.vshop.service.agent.tool.impl;

import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.service.agent.tool.ToolContext;
import com.crystal.vshop.service.agent.tool.ToolInputSchema;
import com.crystal.vshop.service.agent.tool.ToolSupport;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * get_weather 工具：查询城市实时天气（模拟数据，由 hashCode 派生，无需网络）
 */
@Component("get_weather")
public class GetWeatherAgentTool extends AbstractAgentTool {

    @Override
    public String name() {
        return "get_weather";
    }

    @Override
    public String description() {
        return "查询指定城市的实时天气（模拟数据）。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.builder()
                .property("city", ToolInputSchema.TYPE_STRING, "城市名，如：北京")
                .required("city")
                .build();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        Map<String, Object> args = ToolSupport.parse(arguments);
        String city = ToolSupport.text(args, "city");
        int t = 18 + (Math.abs(city.hashCode()) % 15);
        return city + " 晴，" + t + "℃，湿度 " + (40 + Math.abs(city.hashCode()) % 40) + "%（模拟数据）";
    }

}
