package com.crystal.vshop.service.agent.compact;

import com.crystal.vshop.model.agent.MessageEntity;
import com.crystal.vshop.model.agent.ModelConfigEntity;
import com.crystal.vshop.model.agent.ModelInvokeEntity;
import com.crystal.vshop.integration.agent.IAiModelAdapter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 摘要压缩策略：将较旧的历史交由模型压缩为一段摘要，保留最近窗口
 * 摘要失败时自动降级为滑动窗口策略
 */
@Slf4j
@Service("summary")
public class SummaryCompactionStrategy implements ICompactionStrategy {

    private static final String SUMMARY_PROMPT = "请将以下历史对话压缩为一段简洁摘要，"
            + "保留关键事实、用户偏好与未完成任务，控制在 300 字以内：\n\n";

    private final IAiModelAdapter aiModelAdapter;
    private final SlidingWindowCompactionStrategy slidingWindowCompactionStrategy;

    @Value("${agent.compact.window-size:16}")
    private int windowSize;

    public SummaryCompactionStrategy(IAiModelAdapter aiModelAdapter,
                                     SlidingWindowCompactionStrategy slidingWindowCompactionStrategy) {
        this.aiModelAdapter = aiModelAdapter;
        this.slidingWindowCompactionStrategy = slidingWindowCompactionStrategy;
    }

    @Override
    public List<MessageEntity> compact(List<MessageEntity> history, ModelConfigEntity modelConfig) {
        int size = history.size();
        if (size <= windowSize) {
            return history;
        }
        try {
            List<MessageEntity> older = history.subList(0, size - windowSize);
            List<MessageEntity> recent = new ArrayList<>(history.subList(size - windowSize, size));

            String dialogue = older.stream()
                    .map(m -> m.getRole().getCode() + ": " + m.getText())
                    .collect(Collectors.joining("\n"));

            ModelInvokeEntity invoke = ModelInvokeEntity.builder()
                    .modelConfig(modelConfig)
                    .messages(List.of(MessageEntity.user(SUMMARY_PROMPT + dialogue)))
                    .build();
            String summary = aiModelAdapter.call(invoke).getContent();

            List<MessageEntity> compacted = new ArrayList<>();
            compacted.add(MessageEntity.user("[历史摘要] " + summary));
            compacted.add(MessageEntity.assistant("已了解上述摘要内容，请继续。"));
            compacted.addAll(recent);
            return compacted;
        } catch (Exception e) {
            // 摘要失败 → 降级滑动窗口，保证主链路可用
            log.warn("历史摘要压缩失败，降级为滑动窗口策略", e);
            return slidingWindowCompactionStrategy.compact(history, modelConfig);
        }
    }

}
