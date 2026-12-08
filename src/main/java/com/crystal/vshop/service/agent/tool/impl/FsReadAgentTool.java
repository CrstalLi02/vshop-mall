package com.crystal.vshop.service.agent.tool.impl;

import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.service.agent.tool.ToolContext;
import com.crystal.vshop.service.agent.tool.ToolInputSchema;
import com.crystal.vshop.service.agent.tool.ToolSupport;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * fs_read 工具：读文件（带 offset/limit，长文件截断）
 */
@Component("fs_read")
public class FsReadAgentTool extends AbstractAgentTool {

    @Override
    public String name() {
        return "fs_read";
    }

    @Override
    public String description() {
        return "读取文本文件内容。参数: path(必填)、offset(起始行,从1开始)、limit(行数,默认200)。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.builder()
                .property("path", ToolInputSchema.TYPE_STRING, "文件路径（相对路径基于启动目录）")
                .property("offset", ToolInputSchema.TYPE_INTEGER, "起始行号，从 1 开始")
                .property("limit", ToolInputSchema.TYPE_INTEGER, "读取行数，默认 200")
                .required("path")
                .build();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        Map<String, Object> args = ToolSupport.parse(arguments);
        Path file = ToolSupport.resolve(ToolSupport.text(args, "path"));
        if (!Files.isRegularFile(file)) {
            return "错误: 文件不存在 " + file;
        }
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            int offset = Math.max(1, ToolSupport.intArg(args, "offset", 1));
            int limit = ToolSupport.intArg(args, "limit", 200);
            int from = Math.min(offset - 1, lines.size());
            int to = Math.min(from + limit, lines.size());
            StringBuilder sb = new StringBuilder();
            for (int i = from; i < to; i++) {
                sb.append(i + 1).append("| ").append(lines.get(i)).append('\n');
            }
            if (to < lines.size()) {
                sb.append("…(共 ").append(lines.size()).append(" 行，还剩 ")
                        .append(lines.size() - to).append(" 行，可用 offset 续读)");
            }
            return sb.isEmpty() ? "（文件为空）" : ToolSupport.clip(sb.toString(), 8000);
        } catch (Exception e) {
            return "读取失败: " + e.getMessage();
        }
    }

}
