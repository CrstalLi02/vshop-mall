package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * Agent 模型配置持久化对象（agent_model_config）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentModelConfigPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 配置名称 */
    private String configName;

    /** 所属用户，支持每人自定义 */
    private String userId;

    /** 协议类型：openai/anthropic/ollama */
    private String protocolType;

    /** api baseUrl（OpenAI 兼容端点） */
    private String baseUrl;

    /** api 密钥（生产环境建议加密存储） */
    private String apiKey;

    /** 模型名，如 glm-4.7、deepseek-chat */
    private String modelName;

    /** 默认温度 */
    private Double temperature;

    /** 单次最大 token */
    private Integer maxTokens;

    /** 状态：enable/disable */
    private String status;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
