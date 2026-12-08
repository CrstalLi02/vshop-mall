package com.crystal.vshop.model.agent;

import com.crystal.vshop.model.agent.vo.ProtocolTypeEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 模型配置对象
 * 由integration 层repository 实现查库（agent_model_config）后构建回传，随调用链路传递给 IAiModelAdapter
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelConfigEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 配置ID */
    private Long id;

    /** 配置名称 */
    private String configName;

    /** 所属用户 */
    private String userId;

    /** 协议类型 */
    private ProtocolTypeEnumVO protocolType;

    /** api baseUrl */
    private String baseUrl;

    /** api 密钥 */
    private String apiKey;

    /** 模型名称 */
    private String modelName;

    /** 默认温度 */
    private Double temperature;

    /** 单次最大 token */
    private Integer maxTokens;

}
