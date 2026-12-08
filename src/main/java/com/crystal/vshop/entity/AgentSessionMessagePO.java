package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * Agent 会话消息持久化对象（agent_session_message）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentSessionMessagePO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 会话ID */
    private String sessionId;

    /** 会话内顺序号（同一会话内递增） */
    private Integer seq;

    /** 消息角色：user/assistant */
    private String role;

    /** 消息内容（只存最终问答；Loop 中间工具载荷不落库） */
    private String content;

    /** assistant 消息的生成模型 */
    private String modelName;

    /** 该轮 token 消耗 */
    private Long tokens;

    /** 创建时间 */
    private Date createTime;

}
