package com.crystal.vshop.model.agent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Agent 会话对象
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentSessionEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话ID */
    private String sessionId;

    /** 用户ID */
    private String userId;

    /** 会话标题（首条消息截取） */
    private String title;

    /** 本会话绑定的模型配置ID */
    private Long modelConfigId;

}
