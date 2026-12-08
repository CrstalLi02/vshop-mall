package com.crystal.vshop.model.agent.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 消息角色枚举VO
 */
@Getter
@AllArgsConstructor
public enum MessageRoleEnumVO {

    SYSTEM("system", "系统提示"),
    USER("user", "用户输入"),
    ASSISTANT("assistant", "模型回复"),
    TOOL("tool", "工具观察结果"),
    ;

    private final String code;
    private final String desc;

    public static MessageRoleEnumVO fromCode(String code) {
        for (MessageRoleEnumVO role : values()) {
            if (role.getCode().equals(code)) {
                return role;
            }
        }
        throw new IllegalArgumentException("未知消息角色: " + code);
    }

}
