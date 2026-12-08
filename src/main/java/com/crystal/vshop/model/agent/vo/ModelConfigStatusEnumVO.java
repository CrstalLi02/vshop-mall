package com.crystal.vshop.model.agent.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 模型配置状态枚举VO
 */
@Getter
@AllArgsConstructor
public enum ModelConfigStatusEnumVO {

    ENABLE("enable", "启用"),
    DISABLE("disable", "停用"),
    ;

    private final String code;
    private final String desc;

}
