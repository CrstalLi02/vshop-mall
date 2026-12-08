package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * Agent 会话持久化对象（agent_session）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentSessionPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 会话ID（业务唯一标识） */
    private String sessionId;

    /** 用户ID */
    private String userId;

    /** 会话标题（首条消息截取） */
    private String title;

    /** 本会话绑定的模型配置 */
    private Long modelConfigId;

    /** 状态：active/closed */
    private String status;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
