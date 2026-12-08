package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.AgentSessionMessagePO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * Agent 会话消息 DAO
 */
@Mapper
public interface AgentSessionMessageMapper {

    /** 查询会话最近 N 条消息（按 seq 倒序） */
    List<AgentSessionMessagePO> queryRecentBySessionId(@Param("sessionId") String sessionId,
                                                       @Param("limit") int limit);

    /** 查询会话当前最大序号，无消息返回 null */
    Integer queryMaxSeq(String sessionId);

    /** 新增会话消息 */
    void insert(AgentSessionMessagePO agentSessionMessagePO);

}
