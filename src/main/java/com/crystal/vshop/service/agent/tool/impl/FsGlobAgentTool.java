package com.crystal.vshop.service.agent.tool.impl;

import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.service.agent.tool.ToolContext;
import com.crystal.vshop.service.agent.tool.ToolInputSchema;
import com.crystal.vshop.service.agent.tool.ToolSupport;
import org.springframework.stereotype.Component;

import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * fs_glob 工具：按模式找文件（跳过 .git/target/node_modules）
 */
@Component("fs_glob")
public class FsGlobAgentTool extends AbstractAgentTool {

    @Override
    public String name() {
        return "fs_glob";
    }

    @Override
    public String description() {
        return "按 glob 模式查找文件（如 **/*.java、docs/*.md）。返回相对路径列表，最多 50 条。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.builder()
                .property("pattern", ToolInputSchema.TYPE_STRING, "glob 模式，如 **/*.java")
                .required("pattern")
                .build();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        Map<String, Object> args = ToolSupport.parse(arguments);
        String pattern = ToolSupport.stripQuotes(ToolSupport.text(args, "pattern"));
        Path root = Path.of("").toAbsolutePath().normalize();
        PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + pattern);
        List<String> hits = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root, 8)) {
            walk.filter(Files::isRegularFile)
                    .filter(p -> {
                        Path dir = p.getParent();
                        while (dir != null && !dir.equals(root)) {
                            if (ToolSupport.skipDir(dir)) return false;
                            dir = dir.getParent();
                        }
                        return true;
                    })
                    .filter(p -> matcher.matches(root.relativize(p)))
                    .limit(50)
                    .forEach(p -> hits.add(root.relativize(p).toString()));
        } catch (Exception e) {
            return "搜索失败: " + e.getMessage();
        }
        return hits.isEmpty() ? "（无匹配文件）" : String.join("\n", hits);
    }

}
