package com.crystal.vshop.service.agent.tool.impl;

import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.service.agent.tool.ToolContext;
import com.crystal.vshop.service.agent.tool.ToolInputSchema;
import com.crystal.vshop.service.agent.tool.ToolSupport;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * fs_grep 工具：正则搜内容（file:line: text，上限 30 条）
 */
@Component("fs_grep")
public class FsGrepAgentTool extends AbstractAgentTool {

    @Override
    public String name() {
        return "fs_grep";
    }

    @Override
    public String description() {
        return "正则搜索文件内容（ripgrep 语义的教学版）。返回 file:line: text 格式，最多 30 条。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.builder()
                .property("pattern", ToolInputSchema.TYPE_STRING, "正则表达式")
                .property("glob", ToolInputSchema.TYPE_STRING, "可选，文件名过滤如 *.java")
                .required("pattern")
                .build();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        Map<String, Object> args = ToolSupport.parse(arguments);
        String pattern = ToolSupport.stripQuotes(ToolSupport.text(args, "pattern"));
        String glob = ToolSupport.stripQuotes(ToolSupport.text(args, "glob"));
        Path root = Path.of("").toAbsolutePath().normalize();
        PathMatcher fileMatcher = glob == null || glob.isBlank() ? null
                : FileSystems.getDefault().getPathMatcher("glob:" + glob);
        Pattern regex;
        try {
            regex = Pattern.compile(pattern);
        } catch (Exception e) {
            return "错误: 正则表达式无效 " + e.getMessage();
        }
        List<String> hits = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root, 8)) {
            walk.filter(Files::isRegularFile)
                    .filter(p -> fileMatcher == null || fileMatcher.matches(p.getFileName()))
                    .filter(p -> ToolSupport.sizeSafe(p) > 0 && ToolSupport.sizeSafe(p) < 512 * 1024)
                    .forEach(p -> {
                        if (hits.size() >= 30) return;
                        try {
                            List<String> lines = Files.readAllLines(p, StandardCharsets.UTF_8);
                            for (int i = 0; i < lines.size() && hits.size() < 30; i++) {
                                if (regex.matcher(lines.get(i)).find()) {
                                    hits.add(root.relativize(p) + ":" + (i + 1) + ": "
                                            + ToolSupport.clip(lines.get(i).strip(), 120));
                                }
                            }
                        } catch (IOException ignored) {
                            // 不可读文件（二进制等）跳过
                        }
                    });
        } catch (Exception e) {
            return "搜索失败: " + e.getMessage();
        }
        return hits.isEmpty() ? "（无匹配）" : String.join("\n", hits);
    }

}
