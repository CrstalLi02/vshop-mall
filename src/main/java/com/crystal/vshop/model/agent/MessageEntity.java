package com.crystal.vshop.model.agent;

import com.crystal.vshop.model.agent.vo.MessageRoleEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 对话消息对象（与具体模型框架无关的业务消息模型）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 角色 */
    private MessageRoleEnumVO role;

    /** 文本内容；TOOL 角色时为工具观察结果 */
    private String text;

    /** ASSISTANT 角色携带的工具调用请求 */
    private List<ToolCallEntity> toolCalls;

    /** TOOL 角色对应的工具调用ID */
    private String toolCallId;

    /** TOOL 角色对应的工具名称 */
    private String toolName;

    public static MessageEntity user(String text) {
        return MessageEntity.builder().role(MessageRoleEnumVO.USER).text(text).build();
    }

    public static MessageEntity assistant(String text) {
        return MessageEntity.builder().role(MessageRoleEnumVO.ASSISTANT).text(text).build();
    }

    public static MessageEntity toolObservation(String toolCallId, String toolName, String observation) {
        return MessageEntity.builder()
                .role(MessageRoleEnumVO.TOOL)
                .toolCallId(toolCallId)
                .toolName(toolName)
                .text(observation)
                .build();
    }

}
