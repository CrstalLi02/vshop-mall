package com.crystal.vshop.model.agent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 聊天请求对象（业务入参）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatRequestEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户ID */
    private String userId;

    /** 会话ID；为空则新建会话 */
    private String sessionId;

    /** 模型配置ID（用户自定义模型配置） */
    private Long modelConfigId;

    /** 用户输入 */
    private String input;

    /** 会话场景（coding/customer_service 等，决定工具白名单；为空走默认场景） */
    private String scenario;

}
