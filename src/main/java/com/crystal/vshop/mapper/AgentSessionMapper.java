package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.AgentSessionPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * Agent 会话 DAO
 */
@Mapper
public interface AgentSessionMapper {

    /** 按会话ID查询 */
    AgentSessionPO queryBySessionId(String sessionId);

    /** 新增会话 */
    void insert(AgentSessionPO agentSessionPO);

}
