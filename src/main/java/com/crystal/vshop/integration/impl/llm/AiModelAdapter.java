package com.crystal.vshop.integration.impl.llm;

import com.crystal.vshop.integration.agent.IAiModelAdapter;
import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.model.agent.ChatResponseEntity;
import com.crystal.vshop.model.agent.MessageEntity;
import com.crystal.vshop.model.agent.ModelConfigEntity;
import com.crystal.vshop.model.agent.ModelInvokeEntity;
import com.crystal.vshop.model.agent.ToolCallEntity;
import com.crystal.vshop.model.agent.vo.MessageRoleEnumVO;
import com.crystal.vshop.integration.impl.tool.AgentToolCallback;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.client.OpenAIClientAsync;
import com.openai.client.okhttp.OpenAIOkHttpClientAsync;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * AI 模型调用端口实现（封装 Spring AI，唯一技术栈落点）
 * <p>
 * 无状态约束：不注入任何 Dao/Repository，模型凭证与参数全部来自入参 ModelConfigEntity
 * （由 domain 经repository编排查库取得后传入）。ChatModel 实例按「配置ID + 配置指纹」缓存，
 * 配置变更（指纹变化）后自动重建并清理旧实例。
 */
@Slf4j
@Component
public class AiModelAdapter implements IAiModelAdapter {

    /** ChatModel 实例缓存：key = 配置ID + 配置指纹（不含明文凭证，配置变更指纹变化自动重建） */
    private final Map<ModelCacheKey, ChatModel> chatModelGroup = new ConcurrentHashMap<>();

    private static final long READ_TIMEOUT_SECONDS = 120;

    /** 缓存键：配置ID 定位实例，指纹（配置要素的 Objects.hash）感知变更 */
    private record ModelCacheKey(Long configId, int fingerprint) {
    }

    @Override
    public ChatResponseEntity call(ModelInvokeEntity request) {
        InvocationContext ctx = prepare(request);
        try {
            ChatResponse chatResponse = ctx.chatModel().call(new Prompt(ctx.messages(), ctx.options()));
            AssistantMessage output = chatResponse.getResult().getOutput();

            List<ToolCallEntity> toolCalls = new ArrayList<>();
            if (output.hasToolCalls()) {
                for (AssistantMessage.ToolCall toolCall : output.getToolCalls()) {
                    toolCalls.add(ToolCallEntity.builder()
                            .id(toolCall.id())
                            .name(toolCall.name())
                            .arguments(toolCall.arguments())
                            .build());
                }
            }
            Integer totalTokens = readTotalTokens(chatResponse);
            return ChatResponseEntity.builder()
                    .content(output.getText())
                    .toolCalls(toolCalls)
                    .modelName(ctx.config().getModelName())
                    .totalTokens(null == totalTokens ? 0L : totalTokens.longValue())
                    .build();
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            log.error("模型调用异常. model={} baseUrl={}", ctx.config().getModelName(), ctx.config().getBaseUrl(), e);
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "模型调用异常: " + e.getMessage());
        }
    }

    @Override
    public ChatResponseEntity stream(ModelInvokeEntity request, Consumer<String> onDelta) {
        InvocationContext ctx = prepare(request);
        try {
            // 流式模型：文本增量外推，工具调用分片按 id 合并，token 用量累加
            StringBuilder content = new StringBuilder();
            Map<String, ToolCallEntity> toolCallBuffer = new LinkedHashMap<>();
            long[] totalTokens = {0L};

            ctx.chatModel().stream(new Prompt(ctx.messages(), ctx.options()))
                    .doOnNext(chunk -> {
                        if (null == chunk || null == chunk.getResult()) {
                            return;
                        }
                        org.springframework.ai.chat.messages.Message message = chunk.getResult().getOutput();
                        // 工具观察帧（框架内部工具执行的回填）不外推
                        if (message instanceof ToolResponseMessage) {
                            return;
                        }
                        if (!(message instanceof AssistantMessage output)) {
                            return;
                        }
                        if (output.hasToolCalls()) {
                            for (AssistantMessage.ToolCall tc : output.getToolCalls()) {
                                String key = (tc.id() == null || tc.id().isEmpty()) ? tc.name() : tc.id();
                                ToolCallEntity existing = toolCallBuffer.get(key);
                                if (null == existing) {
                                    toolCallBuffer.put(key, ToolCallEntity.builder()
                                            .id(tc.id())
                                            .name(tc.name())
                                            .arguments(null == tc.arguments() ? "" : tc.arguments())
                                            .build());
                                } else {
                                    if (null != tc.name() && !tc.name().isEmpty()) {
                                        existing.setName(tc.name());
                                    }
                                    if (null != tc.arguments()) {
                                        existing.setArguments(existing.getArguments() + tc.arguments());
                                    }
                                }
                            }
                            return;
                        }
                        String text = output.getText();
                        if (null != text && !text.isEmpty()) {
                            content.append(text);
                            if (null != onDelta) {
                                onDelta.accept(text);
                            }
                        }
                        Integer chunkTokens = readTotalTokens(chunk);
                        if (null != chunkTokens) {
                            totalTokens[0] += chunkTokens;
                        }
                    })
                    .blockLast(Duration.ofSeconds(READ_TIMEOUT_SECONDS));

            return ChatResponseEntity.builder()
                    .content(content.toString())
                    .toolCalls(new ArrayList<>(toolCallBuffer.values()))
                    .modelName(ctx.config().getModelName())
                    .totalTokens(totalTokens[0])
                    .build();
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            log.error("模型流式调用异常. model={} baseUrl={}", ctx.config().getModelName(), ctx.config().getBaseUrl(), e);
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "模型调用异常: " + e.getMessage());
        }
    }

    /** 调用上下文：准备阶段的公共产物（配置、ChatModel 实例、消息、参数） */
    private record InvocationContext(ModelConfigEntity config, ChatModel chatModel,
                                     List<Message> messages, OpenAiChatOptions options) {
    }

    /**
     * 公共准备：校验配置 → 取用 ChatModel → 转换消息与工具 → 组装参数
     */
    private InvocationContext prepare(ModelInvokeEntity request) {
        ModelConfigEntity config = request.getModelConfig();
        if (null == config) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "模型配置不能为空");
        }
        ChatModel chatModel = getOrBuildChatModel(config);
        List<ToolCallback> toolCallbacks = convertTools(request.getTools());
        // OpenAiChatModel 要求 options 为 OpenAiChatOptions 类型（其本身实现了 ToolCallingChatOptions）
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model(config.getModelName())
                .temperature(config.getTemperature())
                .maxTokens(config.getMaxTokens())
                .toolCallbacks(toolCallbacks)
                .build();
        return new InvocationContext(config, chatModel, convertMessages(request), options);
    }

    private Integer readTotalTokens(ChatResponse chatResponse) {
        if (null != chatResponse.getMetadata() && null != chatResponse.getMetadata().getUsage()) {
            return chatResponse.getMetadata().getUsage().getTotalTokens();
        }
        return null;
    }

    /**
     * 按配置ID取用或构建 ChatModel，配置指纹（配置要素 hash，不含明文凭证）感知变更：
     * 同一配置ID的要素变更 → 指纹变化 → 自动重建并清理旧实例，防止缓存泄漏。
     */
    private ChatModel getOrBuildChatModel(ModelConfigEntity config) {
        int fingerprint = Objects.hash(config.getBaseUrl(), config.getApiKey(),
                config.getModelName(), config.getTemperature(), config.getMaxTokens());
        ModelCacheKey key = new ModelCacheKey(config.getId(), fingerprint);
        ChatModel chatModel = chatModelGroup.computeIfAbsent(key, k -> buildChatModel(config));
        chatModelGroup.keySet().removeIf(k -> k.configId().equals(config.getId()) && !k.equals(key));
        return chatModel;
    }

    private ChatModel buildChatModel(ModelConfigEntity config) {
        log.info("构建 ChatModel 实例. model={} baseUrl={}", config.getModelName(), config.getBaseUrl());

        OpenAIClient openAiClient = OpenAIOkHttpClient.builder()
                .baseUrl(config.getBaseUrl())
                .apiKey(config.getApiKey())
                .timeout(Duration.ofSeconds(READ_TIMEOUT_SECONDS))
                .build();
        OpenAIClientAsync openAiClientAsync = OpenAIOkHttpClientAsync.builder()
                .baseUrl(config.getBaseUrl())
                .apiKey(config.getApiKey())
                .timeout(Duration.ofSeconds(READ_TIMEOUT_SECONDS))
                .build();

        return OpenAiChatModel.builder()
                .openAiClient(openAiClient)
                .openAiClientAsync(openAiClientAsync)
                .options(OpenAiChatOptions.builder()
                        .model(config.getModelName())
                        .temperature(config.getTemperature())
                        .maxTokens(config.getMaxTokens())
                        .build())
                .build();
    }

    /**
     * 业务消息 → Spring AI 消息
     */
    private List<Message> convertMessages(ModelInvokeEntity request) {
        List<Message> messages = new ArrayList<>();
        if (null != request.getSystemPrompt() && !request.getSystemPrompt().isEmpty()) {
            messages.add(new SystemMessage(request.getSystemPrompt()));
        }
        for (MessageEntity messageEntity : request.getMessages()) {
            MessageRoleEnumVO role = messageEntity.getRole();
            switch (role) {
                case USER -> messages.add(new UserMessage(messageEntity.getText()));
                case ASSISTANT -> {
                    AssistantMessage.Builder<?> builder = AssistantMessage.builder()
                            .content(messageEntity.getText());
                    if (null != messageEntity.getToolCalls() && !messageEntity.getToolCalls().isEmpty()) {
                        builder.toolCalls(messageEntity.getToolCalls().stream()
                                .map(tc -> new AssistantMessage.ToolCall(tc.getId(), "function", tc.getName(), tc.getArguments()))
                                .toList());
                    }
                    messages.add(builder.build());
                }
                case TOOL -> messages.add(ToolResponseMessage.builder()
                        .responses(List.of(new ToolResponseMessage.ToolResponse(
                                messageEntity.getToolCallId(),
                                messageEntity.getToolName(),
                                messageEntity.getText())))
                        .build());
                case SYSTEM -> messages.add(new SystemMessage(messageEntity.getText()));
            }
        }
        return messages;
    }

    /**
     * 业务工具 → Spring AI 工具回调
     */
    private List<ToolCallback> convertTools(List<AbstractAgentTool> tools) {
        List<ToolCallback> callbacks = new ArrayList<>();
        if (null == tools) {
            return callbacks;
        }
        for (AbstractAgentTool tool : tools) {
            callbacks.add(new AgentToolCallback(tool));
        }
        return callbacks;
    }

}
