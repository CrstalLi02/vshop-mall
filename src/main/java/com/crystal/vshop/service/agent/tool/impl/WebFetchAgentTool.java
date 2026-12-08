package com.crystal.vshop.service.agent.tool.impl;

import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.service.agent.tool.ToolContext;
import com.crystal.vshop.service.agent.tool.ToolInputSchema;
import com.crystal.vshop.service.agent.tool.ToolSupport;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/**
 * web_fetch 工具：抓网页并提取正文文本
 */
@Component("web_fetch")
public class WebFetchAgentTool extends AbstractAgentTool {

    private final HttpClient http;

    public WebFetchAgentTool() {
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Override
    public String name() {
        return "web_fetch";
    }

    @Override
    public String description() {
        return "抓取网页并提取正文文本（去 script/style 与 HTML 标签）。用于读文档、查资料。输出最多 8000 字符。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.builder()
                .property("url", ToolInputSchema.TYPE_STRING, "完整 URL，http/https")
                .required("url")
                .build();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        Map<String, Object> args = ToolSupport.parse(arguments);
        String url = ToolSupport.text(args, "url");
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", "xfg-agent/1.0")
                    .GET()
                    .build();
            HttpResponse<String> response = http.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                return "错误: HTTP " + response.statusCode();
            }
            return ToolSupport.clip(htmlToText(response.body()), 8000);
        } catch (Exception e) {
            return "抓取失败: " + e.getMessage();
        }
    }

    /** 极简 HTML → 正文文本（零依赖：去 script/style/注释/标签，折叠空白） */
    private static String htmlToText(String html) {
        return html.replaceAll("(?s)<(script|style|noscript)[^>]*>.*?</\\1>", " ")
                .replaceAll("(?s)<!--.*?-->", " ")
                .replaceAll("<[^>]+>", " ")
                .replaceAll("&nbsp;", " ").replaceAll("&amp;", "&")
                .replaceAll("&lt;", "<").replaceAll("&gt;", ">").replaceAll("&quot;", "\"")
                .replaceAll("[ \\t\\x0B\\f\\r]+", " ")
                .replaceAll("\\n\\s*\\n+", "\n")
                .strip();
    }

}
