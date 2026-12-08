package com.crystal.vshop.service.agent.tool.impl;

import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.service.agent.tool.ToolContext;
import com.crystal.vshop.service.agent.tool.ToolInputSchema;
import com.crystal.vshop.service.agent.tool.ToolSupport;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * calculator 工具：四则运算表达式求值（递归下降解析器，零外部依赖）
 */
@Component("calculator")
public class CalculatorAgentTool extends AbstractAgentTool {

    @Override
    public String name() {
        return "calculator";
    }

    @Override
    public String description() {
        return "计算一次四则运算表达式，如 12*8 或 (3+4)*2。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.builder()
                .property("expression", ToolInputSchema.TYPE_STRING, "四则运算表达式")
                .required("expression")
                .build();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        Map<String, Object> args = ToolSupport.parse(arguments);
        String expr = ToolSupport.text(args, "expression").replaceAll("\\s+", "");
        if (!expr.matches("[0-9+\\-*/().]+")) {
            return "错误: 表达式只能包含数字与 + - * / ( )";
        }
        return expr + " = " + Calc.eval(expr);
    }

    /** 四则运算求值器（递归下降：expr → term → factor） */
    static final class Calc {
        private int pos = -1;
        private char ch;
        private final String s;

        private Calc(String s) {
            this.s = s;
        }

        static String eval(String expr) {
            try {
                Calc c = new Calc(expr);
                c.next();
                double v = c.expr();
                if (c.pos < c.s.length()) {
                    return "错误: 表达式无法完整解析";
                }
                return format(v);
            } catch (Exception e) {
                return "错误: " + e.getMessage();
            }
        }

        private static String format(double v) {
            return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(Math.round(v * 1e6) / 1e6);
        }

        private void next() {
            ch = (++pos < s.length()) ? s.charAt(pos) : '\0';
        }

        private double expr() {
            double v = term();
            while (ch == '+' || ch == '-') {
                char op = ch;
                next();
                v = op == '+' ? v + term() : v - term();
            }
            return v;
        }

        private double term() {
            double v = factor();
            while (ch == '*' || ch == '/') {
                char op = ch;
                next();
                double f = factor();
                if (op == '/' && f == 0) {
                    throw new ArithmeticException("除零");
                }
                v = op == '*' ? v * f : v / f;
            }
            return v;
        }

        private double factor() {
            if (ch == '(') {
                next();
                double v = expr();
                if (ch != ')') {
                    throw new IllegalStateException("括号不匹配");
                }
                next();
                return v;
            }
            if (ch == '-') {
                next();
                return -factor();
            }
            int start = pos;
            while (Character.isDigit(ch) || ch == '.') {
                next();
            }
            if (start == pos) {
                throw new IllegalStateException("缺少数字");
            }
            return Double.parseDouble(s.substring(start, pos));
        }
    }

}
