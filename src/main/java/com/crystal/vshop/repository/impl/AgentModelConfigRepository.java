package com.crystal.vshop.repository.impl;

import com.crystal.vshop.repository.agent.IAgentModelConfigRepository;
import com.crystal.vshop.model.agent.ModelConfigEntity;
import com.crystal.vshop.model.agent.vo.ModelConfigStatusEnumVO;
import com.crystal.vshop.model.agent.vo.ProtocolTypeEnumVO;
import com.crystal.vshop.mapper.AgentModelConfigMapper;
import com.crystal.vshop.entity.AgentModelConfigPO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Agent 模型配置repository 实现（实现 domain 接口，查库取得配置对象回传 domain）
 */
@Repository
public class AgentModelConfigRepository implements IAgentModelConfigRepository {

    @Resource
    private AgentModelConfigMapper agentModelConfigMapper;

    @Override
    public ModelConfigEntity queryEnabledById(Long configId) {
        AgentModelConfigPO configPO = agentModelConfigMapper.queryById(configId);
        if (null == configPO
                || !ModelConfigStatusEnumVO.ENABLE.getCode().equals(configPO.getStatus())) {
            return null;
        }
        return toEntity(configPO);
    }

    @Override
    public List<ModelConfigEntity> queryByUserId(String userId) {
        return agentModelConfigMapper.queryByUserId(userId).stream()
                .filter(po -> ModelConfigStatusEnumVO.ENABLE.getCode().equals(po.getStatus()))
                .map(this::toEntity)
                .toList();
    }

    @Override
    public ModelConfigEntity queryPlatformDefault() {
        AgentModelConfigPO configPO = agentModelConfigMapper.queryPlatformDefault();
        return null == configPO ? null : toEntity(configPO);
    }

    private ModelConfigEntity toEntity(AgentModelConfigPO configPO) {
        return ModelConfigEntity.builder()
                .id(configPO.getId())
                .configName(configPO.getConfigName())
                .userId(configPO.getUserId())
                .protocolType(ProtocolTypeEnumVO.fromCode(configPO.getProtocolType()))
                .baseUrl(configPO.getBaseUrl())
                .apiKey(configPO.getApiKey())
                .modelName(configPO.getModelName())
                .temperature(configPO.getTemperature())
                .maxTokens(configPO.getMaxTokens())
                .build();
    }

}
