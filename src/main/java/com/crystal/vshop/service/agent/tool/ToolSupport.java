package com.crystal.vshop.service.agent.tool;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * 工具共享支撑：参数解析、路径解析、输出截断等横切逻辑。
 * <p>
 * 边界纪律（固化自 ToyHarness）：相对路径一律解析到启动目录（cwd）为根；
 * 所有"工具观察"都会截断，防止稀释上下文。
 */
public final class ToolSupport {

    private ToolSupport() {
    }

    /** 解析模型入参 JSON 为 Map（空参返回空 Map） */
    public static Map<String, Object> parse(String arguments) {
        if (null == arguments || arguments.isBlank()) {
            return Map.of();
        }
        try {
            return JSON.parseObject(arguments, new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception e) {
            return Map.of();
        }
    }

    /** 参数便捷取值：缺失按空串处理，由工具自行校验 */
    public static String text(Map<String, Object> args, String key) {
        Object v = args.get(key);
        return v == null ? "" : String.valueOf(v);
    }

    /** 参数便捷取整 */
    public static int intArg(Map<String, Object> args, String key, int def) {
        Object v = args.get(key);
        if (v instanceof Number n) return n.intValue();
        try {
            return v == null ? def : Integer.parseInt(String.valueOf(v));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /** 相对路径解析根：启动目录。绝对路径原样使用。模型传参常带 "..." 引号，先剥掉 */
    public static Path resolve(String path) {
        String p = stripQuotes(path == null ? "" : path.strip());
        Path file = Path.of(p);
        return file.isAbsolute() ? file.normalize()
                : Path.of("").toAbsolutePath().normalize().resolve(file).normalize();
    }

    /** 跳过毫无检索价值的目录（glob/grep 遍历时） */
    public static boolean skipDir(Path dir) {
        String name = dir.getFileName() == null ? "" : dir.getFileName().toString();
        return name.startsWith(".") || List.of("target", "node_modules", "build", "out", "dist").contains(name);
    }

    /** 输出截断：工具观察过长会稀释上下文 */
    public static String clip(String s, int max) {
        return s.length() > max ? s.substring(0, max) + "\n…(已截断)" : s;
    }

    /** 剥成对包裹的首尾引号（模型传参常带 "..."，不经 shell 不会自动剥） */
    public static String stripQuotes(String v) {
        if (v != null && v.length() >= 2
                && ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'")))) {
            return v.substring(1, v.length() - 1);
        }
        return v;
    }

    /** 安全读取文件大小（IO 失败返回 -1） */
    public static long sizeSafe(Path p) {
        try {
            return java.nio.file.Files.size(p);
        } catch (Exception e) {
            return -1;
        }
    }

    /** 金额格式化：业务内金额单位为"分"，观察文本统一转"元"并带单位（null 返回占位符） */
    public static String yuan(Integer fen) {
        if (null == fen) {
            return "—";
        }
        return String.format("%.2f 元", fen / 100.0);
    }

    /** 时间格式化：Date → "yyyy-MM-dd HH:mm"（null 返回占位符） */
    public static String time(java.util.Date date) {
        if (null == date) {
            return "—";
        }
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(date);
    }

}
