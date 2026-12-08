package com.crystal.vshop.service.flow.agent.node;

import com.crystal.vshop.service.flow.agent.AbstractAgentChatFlowSupport;
import com.crystal.vshop.service.flow.agent.factory.DefaultAgentChatFlowFactory;
import com.crystal.vshop.model.agent.ChatRequestEntity;
import com.crystal.vshop.model.agent.ChatResponseEntity;
import com.crystal.vshop.model.agent.ModelConfigEntity;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

/**
 * 装载模型配置节点 —— 经 domain repository 接口查库（infrastructure 实现）取得启用配置，
 * 放入动态上下文供后续节点使用；配置与执行分离，Port 只消费传入配置
 */
@Slf4j
@Service("agentChatLoadModelConfigNode")
public class LoadModelConfigNode extends AbstractAgentChatFlowSupport {

    @Resource(name = "agentChatBuildContextNode")
    private BuildContextNode buildContextNode;

    /** 平台共享模型配置归属用户标识（客服等平台级场景共用，种子数据 user_id='platform'） */
    private static final String PLATFORM_MODEL_OWNER = "platform";

    @Override
    protected ChatResponseEntity doApply(ChatRequestEntity requestParameter,
                                         DefaultAgentChatFlowFactory.DynamicContext dynamicContext) throws Exception {
        ModelConfigEntity modelConfig;
        if (requestParameter.getModelConfigId() == null) {
            // 未指定模型配置：优先用户自有配置，无则回落平台共享配置（商城客服等平台级场景）
            modelConfig = firstEnabled(modelConfigRepository.queryByUserId(requestParameter.getUserId()));
            if (modelConfig == null) {
                modelConfig = modelConfigRepository.queryPlatformDefault();
            }
            if (modelConfig == null) {
                log.warn("Agent 聊天编排 LoadModelConfigNode. 用户无模型配置且平台共享配置缺失. userId={}",
                        requestParameter.getUserId());
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "暂无可用的模型配置，请联系管理员");
            }
            log.info("Agent 聊天编排 LoadModelConfigNode. 回落默认配置. userId={} configId={}",
                    requestParameter.getUserId(), modelConfig.getId());
        } else {
            modelConfig = modelConfigRepository.queryEnabledById(requestParameter.getModelConfigId());
            if (null == modelConfig) {
                log.warn("Agent 聊天编排 LoadModelConfigNode. 模型配置不存在或已停用: {}", requestParameter.getModelConfigId());
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(),
                        "模型配置不存在或已停用: " + requestParameter.getModelConfigId());
            }
        }
        // 归属校验：多用户隔离，禁止使用他人模型配置（他人 apiKey 含费用与安全风险）；
        // 平台共享配置（user_id='platform'）放行所有登录用户
        if (StringUtils.isNotBlank(requestParameter.getUserId())
                && StringUtils.isNotBlank(modelConfig.getUserId())
                && !requestParameter.getUserId().equals(modelConfig.getUserId())
                && !PLATFORM_MODEL_OWNER.equals(modelConfig.getUserId())) {
            log.warn("Agent 聊天编排 LoadModelConfigNode. 用户{} 越权使用配置{}", requestParameter.getUserId(), modelConfig.getId());
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(),
                    "无权使用该模型配置: " + requestParameter.getModelConfigId());
        }
        dynamicContext.setModelConfig(modelConfig);

        return router(requestParameter, dynamicContext);
    }

    private ModelConfigEntity firstEnabled(java.util.List<ModelConfigEntity> configs) {
        if (configs == null || configs.isEmpty()) {
            return null;
        }
        return configs.stream().findFirst().orElse(null);
    }

    @Override
    public StrategyHandler<ChatRequestEntity, DefaultAgentChatFlowFactory.DynamicContext, ChatResponseEntity> get(
            ChatRequestEntity requestParameter, DefaultAgentChatFlowFactory.DynamicContext dynamicContext) {
        return buildContextNode;
    }

}
