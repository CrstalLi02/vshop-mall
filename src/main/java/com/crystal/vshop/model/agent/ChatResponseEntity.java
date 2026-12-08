package com.crystal.vshop.model.agent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 聊天响应对象
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话ID */
    private String sessionId;

    /** 最终回复内容 */
    private String content;

    /** ASSISTANT 消息携带的工具调用请求（Loop 中间产物） */
    private List<ToolCallEntity> toolCalls;

    /** 生成模型 */
    private String modelName;

    /** 总 token 消耗 */
    private Long totalTokens;

    /** Agent Loop 轮次 */
    private Integer rounds;

}
