package com.crystal.vshop.service.agent.tool;

import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 工具入参 Schema 对象（JSON Schema 的业务内模型）
 * <p>
 * 目标：工具的 inputSchema 不再手写 JSON 字符串，统一按对象方式构建、
 * 由对象内置序列化方法输出，便于集中管理与编译期检查。
 * <p>
 * 结构：type 固定为 object，properties 为有序属性表，required 为必填属性名列表。
 * 使用方式（链式装配，属性按声明顺序输出）：
 * <pre>
 * return ToolInputSchema.builder()
 *         .property("pattern", ToolInputSchema.TYPE_STRING, "glob 模式，如 **&#47;*.java")
 *         .required("pattern")
 *         .build();
 * </pre>
 * 无参工具使用 {@link #empty()}。
 */
public class ToolInputSchema {

    /** 属性类型常量：字符串 */
    public static final String TYPE_STRING = "string";
    /** 属性类型常量：整数 */
    public static final String TYPE_INTEGER = "integer";
    /** 属性类型常量：布尔 */
    public static final String TYPE_BOOLEAN = "boolean";

    /** 属性表（LinkedHashMap 保证序列化顺序 = 声明顺序） */
    private final Map<String, Property> properties = new LinkedHashMap<>();

    /** 必填属性名列表 */
    private final List<String> required = new ArrayList<>();

    private ToolInputSchema() {
    }

    /** 获取构建器 */
    public static Builder builder() {
        return new Builder();
    }

    /** 无属性 Schema（输出 {"type":"object","properties":{}}） */
    public static ToolInputSchema empty() {
        return new ToolInputSchema();
    }

    /**
     * 属性定义（内部类）：属性名 + JSON 类型 + 给模型看的描述
     */
    @Getter
    public static class Property {

        private final String name;
        private final String type;
        private final String description;

        private Property(String name, String type, String description) {
            this.name = name;
            this.type = type;
            this.description = description;
        }

    }

    /**
     * 构建器（内部类）：链式装配属性与必填项
     */
    public static class Builder {

        private final ToolInputSchema schema = new ToolInputSchema();

        /**
         * 添加一个属性
         *
         * @param name        属性名
         * @param type        JSON 类型（TYPE_STRING / TYPE_INTEGER / TYPE_BOOLEAN）
         * @param description 给模型看的用途描述
         */
        public Builder property(String name, String type, String description) {
            schema.properties.put(name, new Property(name, type, description));
            return this;
        }

        /**
         * 声明必填属性名（可变参数，按传入顺序输出）
         */
        public Builder required(String... names) {
            Collections.addAll(schema.required, names);
            return this;
        }

        public ToolInputSchema build() {
            return schema;
        }
    }

    /**
     * 内置序列化：输出标准 JSON Schema 字符串
     * <p>
     * 属性顺序与声明顺序一致（LinkedHashMap），description 做 JSON 转义，
     * 不依赖外部序列化库，输出确定且无歧义。
     */
    public String toJson() {
        StringBuilder json = new StringBuilder("{\"type\":\"object\",\"properties\":{");
        boolean first = true;
        for (Property property : properties.values()) {
            if (!first) {
                json.append(',');
            }
            first = false;
            json.append('"').append(escape(property.getName())).append("\":{\"type\":\"")
                    .append(property.getType()).append("\",\"description\":\"")
                    .append(escape(property.getDescription())).append("\"}");
        }
        json.append("},\"required\":[");
        for (int i = 0; i < required.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append('"').append(escape(required.get(i))).append('"');
        }
        json.append("]}");
        return json.toString();
    }

    /** Schema 只读视图：属性表 */
    public Map<String, Property> getProperties() {
        return Collections.unmodifiableMap(properties);
    }

    /** Schema 只读视图：必填项 */
    public List<String> getRequired() {
        return Collections.unmodifiableList(required);
    }

    /**
     * JSON 字符串转义：反斜杠、双引号、换行、制表符等控制字符
     */
    private String escape(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(text.length() + 8);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '\\' -> out.append("\\\\");
                case '"' -> out.append("\\\"");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.toString();
    }

}
