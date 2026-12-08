package com.crystal.vshop.controller;

import com.crystal.vshop.dto.AgentChatRequestDTO;
import com.crystal.vshop.dto.AgentChatResponseDTO;
import com.crystal.vshop.common.response.Response;
import com.crystal.vshop.service.flow.IAgentChatFlowService;
import com.crystal.vshop.model.agent.AgentCardEntity;
import com.crystal.vshop.model.agent.ChatRequestEntity;
import com.crystal.vshop.model.agent.ChatResponseEntity;
import com.crystal.vshop.common.AuthContext;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Agent 聊天入站适配器
 * 职责：DTO 校验与转换 → 调用 flow 层 → 包装 Response；不做任何业务逻辑
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/agent")
public class AgentController {

    /** SSE 推送线程池：SSE 需在独立线程完成模型调用与增量推送，不占用容器请求线程 */
    private final ExecutorService sseExecutor = Executors.newFixedThreadPool(8, r -> {
        Thread t = new Thread(r, "agent-sse-" + r.hashCode());
        t.setDaemon(true);
        return t;
    });

    @Resource
    private IAgentChatFlowService agentChatFlowService;

    @PostMapping("/chat")
    public Response<AgentChatResponseDTO> chat(@RequestBody AgentChatRequestDTO requestDTO) {
        try {
            log.info("Agent 聊天请求. userId={} sessionId={} modelConfigId={}",
                    requestDTO.getUserId(), requestDTO.getSessionId(), requestDTO.getModelConfigId());

            // DTO → 业务入参
            ChatRequestEntity requestEntity = buildRequestEntity(requestDTO);

            ChatResponseEntity responseEntity = agentChatFlowService.chat(requestEntity);

            // 业务出参 → DTO
            return Response.<AgentChatResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(toResponseDTO(responseEntity))
                    .build();
        } catch (AppException e) {
            log.warn("Agent 聊天业务异常: {}", e.getInfo());
            return Response.<AgentChatResponseDTO>builder()
                    .code(e.getCode())
                    .info(e.getInfo())
                    .build();
        } catch (Exception e) {
            log.error("Agent 聊天系统异常", e);
            return Response.<AgentChatResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    /**
     * 流式对话（SSE）。
     * <pre>
     * event: message  data: 文本增量（多次推送）
     * event: done     data: {"sessionId":...,"content":...,"modelName":...,"totalTokens":...,"rounds":...}
     * event: error    data: {"code":...,"info":...}
     * </pre>
     */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@RequestBody AgentChatRequestDTO requestDTO) {
        log.info("Agent 流式聊天请求. userId={} sessionId={} modelConfigId={}",
                requestDTO.getUserId(), requestDTO.getSessionId(), requestDTO.getModelConfigId());

        SseEmitter emitter = new SseEmitter(180_000L);
        AtomicBoolean completed = new AtomicBoolean(false);
        ChatRequestEntity requestEntity = buildRequestEntity(requestDTO);

        sseExecutor.execute(() -> {
            try {
                // 导购卡片推送：工具查询到的商品/优惠券结构化数据，经独立 card 事件发给前端渲染
                Consumer<AgentCardEntity> onCard = card -> {
                    try {
                        emitter.send(SseEmitter.event().name("card").data(JSON.toJSONString(card)));
                    } catch (Exception e) {
                        log.warn("SSE 卡片推送失败（忽略）: {}", e.getMessage());
                    }
                };
                ChatResponseEntity responseEntity = agentChatFlowService.chatStream(requestEntity, delta -> {
                    try {
                        emitter.send(SseEmitter.event().name("message").data(delta));
                    } catch (Exception e) {
                        throw new AppException(ResponseCode.UN_ERROR.getCode(), "SSE 推送中断: " + e.getMessage());
                    }
                }, onCard);
                // 完成事件：模型后的完整回复（含 sessionId 供多轮续聊）
                emitter.send(SseEmitter.event().name("done").data(JSON.toJSONString(toResponseDTO(responseEntity))));
                completed.set(true);
                emitter.complete();
            } catch (AppException e) {
                log.warn("Agent 流式聊天业务异常: {}", e.getInfo());
                sendError(emitter, completed, e.getCode(), e.getInfo());
            } catch (Exception e) {
                log.error("Agent 流式聊天系统异常", e);
                sendError(emitter, completed, ResponseCode.UN_ERROR.getCode(), ResponseCode.UN_ERROR.getInfo());
            }
        });

        emitter.onTimeout(() -> completed.set(true));
        emitter.onError(t -> completed.set(true));
        return emitter;
    }

    private ChatRequestEntity buildRequestEntity(AgentChatRequestDTO requestDTO) {
        // 身份由宿主层显式下发（取登录态），忽略客户端传入的 userId——模型/会话不可伪造身份
        return ChatRequestEntity.builder()
                .userId(AuthContext.getUserId())
                .sessionId(requestDTO.getSessionId())
                .modelConfigId(requestDTO.getModelConfigId())
                .input(requestDTO.getInput())
                .scenario(requestDTO.getScenario())
                .build();
    }

    private AgentChatResponseDTO toResponseDTO(ChatResponseEntity responseEntity) {
        return AgentChatResponseDTO.builder()
                .sessionId(responseEntity.getSessionId())
                .content(responseEntity.getContent())
                .modelName(responseEntity.getModelName())
                .totalTokens(responseEntity.getTotalTokens())
                .rounds(responseEntity.getRounds())
                .build();
    }

    private void sendError(SseEmitter emitter, AtomicBoolean completed, String code, String info) {
        if (completed.getAndSet(true)) {
            return;
        }
        try {
            emitter.send(SseEmitter.event().name("error")
                    .data(JSON.toJSONString(java.util.Map.of("code", code, "info", info))));
            emitter.complete();
        } catch (Exception ignored) {
            // 连接已断开，无需处理
        }
    }

}
