package com.crystal.vshop.model.agent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 会话消息对象（持久化视图）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionMessageEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话ID */
    private String sessionId;

    /** 会话内顺序号 */
    private Integer seq;

    /** 角色编码（user/assistant） */
    private String role;

    /** 消息内容 */
    private String content;

    /** assistant 消息的生成模型 */
    private String modelName;

    /** 该轮 token 消耗 */
    private Long tokens;

}
