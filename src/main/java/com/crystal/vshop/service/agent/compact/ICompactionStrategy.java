package com.crystal.vshop.service.agent.compact;

import com.crystal.vshop.model.agent.MessageEntity;
import com.crystal.vshop.model.agent.ModelConfigEntity;

import java.util.List;

/**
 * 历史压缩策略接口（策略模式）
 */
public interface ICompactionStrategy {

    /**
     * 压缩会话历史上下文
     * @param history    历史消息（按时间升序）
     * @param modelConfig 模型配置（摘要策略调用模型时使用）
     * @return 压缩后的上下文
     */
    List<MessageEntity> compact(List<MessageEntity> history, ModelConfigEntity modelConfig);

}
