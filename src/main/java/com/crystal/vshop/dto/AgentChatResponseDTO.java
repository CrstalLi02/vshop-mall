package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Agent 聊天响应 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentChatResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话ID */
    private String sessionId;

    /** 回复内容 */
    private String content;

    /** 生成模型 */
    private String modelName;

    /** 总 token 消耗 */
    private Long totalTokens;

    /** Agent Loop 轮次 */
    private Integer rounds;

}
