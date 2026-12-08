package com.crystal.vshop.service.agent.guard.filter;

import cn.bugstack.wrench.design.framework.link.model2.handler.ILogicHandler;
import com.crystal.vshop.model.agent.InputGuardCommandEntity;
import com.crystal.vshop.service.agent.guard.AgentGuardChainFactory;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * 敏感词护栏过滤器（链尾节点）
 */
@Component
public class SensitiveWordGuardFilter implements ILogicHandler<
        InputGuardCommandEntity, AgentGuardChainFactory.InputGuardContext, Boolean> {

    /** 敏感词列表，逗号分隔（可通过配置扩展） */
    @Value("${agent.guard.sensitive-words:root,rm -rf,drop database}")
    private String sensitiveWords;

    @Override
    public Boolean apply(InputGuardCommandEntity requestParameter,
                         AgentGuardChainFactory.InputGuardContext dynamicContext) throws Exception {
        String input = requestParameter.getInput();
        List<String> words = Arrays.asList(sensitiveWords.split(","));
        for (String word : words) {
            String trimmed = word.trim();
            if (!trimmed.isEmpty() && input.toLowerCase().contains(trimmed.toLowerCase())) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "输入包含受限词汇: " + trimmed);
            }
        }
        // 链尾节点：全部通过 → 终止链并返回
        return stop(requestParameter, dynamicContext, true);
    }

}
