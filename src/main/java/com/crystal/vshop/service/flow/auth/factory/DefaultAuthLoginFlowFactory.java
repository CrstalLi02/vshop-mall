package com.crystal.vshop.service.flow.auth.factory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.auth.node.RootNode;
import com.crystal.vshop.model.auth.UserModel;
import com.crystal.vshop.model.auth.AuthTokenEntity;
import com.crystal.vshop.model.auth.LoginCommandEntity;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 认证登录流程流程工厂
 * <p>
 * 提供流程入口（根节点策略处理器）与动态上下文（跨节点传递中间产物）。
 * 流程：RootNode → VerifyCredentialNode → CheckUserStatusNode → IssueTokenNode → PersistLoginNode
 */
@Service
public class DefaultAuthLoginFlowFactory {

    @Resource(name = "authLoginRootNode")
    private RootNode rootNode;

    /**
     * 获取流程处理器（根节点）
     */
    public StrategyHandler<LoginCommandEntity, DynamicContext, AuthTokenEntity> strategyHandler() {
        return rootNode;
    }

    /**
     * 动态上下文：承载流程执行中的共享数据
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = false)
    public static class DynamicContext extends cn.bugstack.wrench.design.framework.tree.DynamicContext {

        /** 装载并校验通过的用户模型（VerifyCredentialNode 产出） */
        private UserModel user;

        /** 签发的双令牌（IssueTokenNode 产出） */
        private AuthTokenEntity authToken;

    }

}
