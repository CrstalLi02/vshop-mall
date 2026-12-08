package com.crystal.vshop.integration.agent;

import com.crystal.vshop.model.agent.ChatResponseEntity;
import com.crystal.vshop.model.agent.ModelInvokeEntity;

import java.util.function.Consumer;

/**
 * AI 模型调用端口（适配层接口，domain 定义、infrastructure 实现）
 * <p>
 * 无状态约束：本端口不持有任何凭证与数据访问能力，
 * 模型配置（apiKey/baseUrl/model 等）一律由 domain 经repository编排查得后随 ModelInvokeEntity 传入。
 * 具体模型框架（Spring AI / SDK）被完全封装在 infrastructure 实现内，domain 不感知。
 */
public interface IAiModelAdapter {

    /**
     * 同步调用模型（含工具调用协议转换）
     * @param request 模型调用对象（配置 + 消息 + 工具）
     * @return 模型回复（内容 / 工具调用请求 / token 用量）
     */
    ChatResponseEntity call(ModelInvokeEntity request);

    /**
     * 流式调用模型（SSE 增量回传 + 工具调用协议转换）
     * <p>
     * 阻塞式流：模型生成过程中，文本增量经 onDelta 回调逐段外推（供上层 SSE 推送）；
     * 方法在流结束后返回完整模型结果（含工具调用请求与 token 用量），
     * 与 {@link #call(ModelInvokeEntity)} 的返回契约保持一致。
     * @param request 模型调用对象（配置 + 消息 + 工具）
     * @param onDelta 文本增量回调（可为 null；工具执行等非文本阶段不会触发）
     * @return 模型后的完整模型回复
     */
    ChatResponseEntity stream(ModelInvokeEntity request, Consumer<String> onDelta);

}
