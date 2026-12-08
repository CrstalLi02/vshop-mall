package com.crystal.vshop.service.agent.tool.impl;

import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.service.agent.tool.ToolContext;
import com.crystal.vshop.service.agent.tool.ToolInputSchema;
import com.crystal.vshop.service.agent.tool.ToolSupport;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * fs_write 工具：写文件（自动建父目录；整文件覆盖，改文件优先 fs_edit）
 */
@Component("fs_write")
public class FsWriteAgentTool extends AbstractAgentTool {

    @Override
    public String name() {
        return "fs_write";
    }

    @Override
    public String description() {
        return "写入文件（整文件覆盖，自动创建父目录）。修改已有文件请优先用 fs_edit，防止误覆盖。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.builder()
                .property("path", ToolInputSchema.TYPE_STRING, "目标文件路径")
                .property("content", ToolInputSchema.TYPE_STRING, "完整文件内容")
                .required("path", "content")
                .build();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        Map<String, Object> args = ToolSupport.parse(arguments);
        Path file = ToolSupport.resolve(ToolSupport.text(args, "path"));
        String content = ToolSupport.text(args, "content");
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            Files.writeString(file, content, StandardCharsets.UTF_8);
            return "已写入 " + file + "（" + content.length() + " 字符）";
        } catch (Exception e) {
            return "写入失败: " + e.getMessage();
        }
    }

}
