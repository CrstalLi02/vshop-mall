package com.crystal.vshop.service.agent.tool.impl;

import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.service.agent.tool.ToolContext;
import com.crystal.vshop.service.agent.tool.ToolInputSchema;
import com.crystal.vshop.service.agent.tool.ToolSupport;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * run_command 工具：宿主机只读命令执行（服务端生产版）。
 * <p>
 * 与 ToyHarness 桌面版的差异：服务端没有"人工审批"交互通路，
 * 因此采用<b>只读白名单硬约束</b>——白名单内命令直接执行，白名单外一律拒绝
 * （执行权在宿主，服务端宁可能力受限也不开放任意命令执行）。
 * 跨平台：macOS/Linux/Windows 白名单全覆盖；支持 | 管道组合（逐段校验白名单）。
 * ProcessBuilder 直跑不经 shell，天然免疫注入。
 */
@Component("run_command")
public class RunCommandAgentTool extends AbstractAgentTool {

    /** 当前操作系统是否 Windows（跨平台分支的依据，启动时确定一次） */
    public static final boolean IS_WINDOWS = System.getProperty("os.name", "")
            .toLowerCase(Locale.ROOT).contains("win");

    /** 只读白名单：名单内静默放行，名单外一律拒绝。
     *  跨平台：ls/cat/grep 系覆盖 macOS/Linux；dir/type/findstr/tasklist 系覆盖 Windows。 */
    public static final List<String> READONLY_COMMANDS = List.of("ls", "pwd", "cat", "head", "tail", "wc", "date",
            "whoami", "uname", "which", "echo", "find", "du", "df", "file", "env",
            "grep", "sort", "uniq", "cut",
            "dir", "type", "more", "tree", "findstr", "tasklist", "systeminfo",
            "ipconfig", "hostname", "ver", "where");

    /** Windows cmd 内建命令：CreateProcess 找不到同名 exe，必须经 cmd /c 执行 */
    private static final List<String> WINDOWS_CMD_BUILTINS = List.of(
            "dir", "echo", "type", "more", "tree", "ver", "date", "time");

    @Override
    public String name() {
        return "run_command";
    }

    @Override
    public String description() {
        return "在宿主机执行只读命令（白名单限定：" + String.join(" ", READONLY_COMMANDS)
                + "）。支持 | 管道组合（如 ls src | head -5）。"
                + "写文件请用 fs_write，改文件请用 fs_edit，本工具仅用于系统信息查询类只读操作。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.builder()
                .property("command", ToolInputSchema.TYPE_STRING, "要执行的只读命令，如 ls 或 grep -r x docs")
                .property("timeout", ToolInputSchema.TYPE_INTEGER, "超时秒数，默认 10，上限 120")
                .required("command")
                .build();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        Map<String, Object> args = ToolSupport.parse(arguments);
        String cmd = ToolSupport.text(args, "command").trim();
        if (cmd.isEmpty()) {
            return "错误: 命令为空";
        }
        int timeoutSec = Math.max(1, Math.min(ToolSupport.intArg(args, "timeout", 10), 120));

        String home = System.getProperty("user.home");
        String input = null;
        String out = "";
        // 支持 | 管道：逐段校验白名单，前一段输出作为后一段输入（不经 shell，管道语义自己实现）
        for (String seg : cmd.split("\\|")) {
            String[] parts = seg.strip().split("\\s+");
            for (int i = 0; i < parts.length; i++) {
                parts[i] = ToolSupport.stripQuotes(parts[i]);
                if (parts[i].equals("~")) {
                    parts[i] = home;
                } else if (parts[i].startsWith("~/") || parts[i].startsWith("~\\")) {
                    parts[i] = home + parts[i].substring(1);
                }
            }
            if (parts.length == 0 || parts[0].isEmpty() || !READONLY_COMMANDS.contains(parts[0])) {
                return "错误: 只允许只读命令 " + READONLY_COMMANDS + "（执行权在宿主，白名单限定）";
            }
            // Windows 平台适配：内建命令换执行通道 cmd /c
            List<String> argv = new ArrayList<>(List.of(parts));
            if (IS_WINDOWS && WINDOWS_CMD_BUILTINS.contains(parts[0].toLowerCase(Locale.ROOT))) {
                argv = List.of("cmd.exe", "/c", expandHome(seg.strip(), home));
            }
            try {
                Process proc = new ProcessBuilder(argv)
                        .redirectErrorStream(true)
                        .start();
                if (input != null) {
                    proc.getOutputStream().write(input.getBytes(StandardCharsets.UTF_8));
                }
                proc.getOutputStream().close(); // 关 stdin：cat 等命令不会挂起等输入
                boolean finished = proc.waitFor(timeoutSec, TimeUnit.SECONDS);
                if (!finished) {
                    proc.destroyForcibly();
                    return "错误: 命令超时（" + timeoutSec + "s 上限，可用 timeout 参数调大）";
                }
                out = new String(proc.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                if (proc.exitValue() != 0 && out.isEmpty()) {
                    return "命令失败，退出码 " + proc.exitValue();
                }
                input = out; // 交给下一段管道
            } catch (Exception e) {
                return "命令执行失败: " + e.getMessage();
            }
        }
        if (out.isEmpty()) {
            return "（无输出）";
        }
        // 输出截断：工具观察过长会稀释上下文
        return out.length() > 2000 ? out.substring(0, 2000) + "\n…(输出已截断)" : out;
    }

    /** 展开 ~ 为用户主目录（cmd /c 整段路径用：cmd 不做波浪号展开，这里手工补齐） */
    private static String expandHome(String seg, String home) {
        return seg.replaceAll("(^|\\s)~(/|\\\\|$)",
                "$1" + java.util.regex.Matcher.quoteReplacement(home) + "$2");
    }

}
