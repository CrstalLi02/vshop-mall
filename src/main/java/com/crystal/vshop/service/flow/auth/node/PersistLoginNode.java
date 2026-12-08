package com.crystal.vshop.service.flow.auth.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.auth.AbstractAuthLoginFlowSupport;
import com.crystal.vshop.service.flow.auth.factory.DefaultAuthLoginFlowFactory;
import com.crystal.vshop.model.auth.UserModel;
import com.crystal.vshop.model.auth.AuthTokenEntity;
import com.crystal.vshop.model.auth.LoginCommandEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 登录态落地节点 —— 结束节点：成功日志已由策略内记录，此处返回双令牌
 */
@Slf4j
@Service("authLoginPersistLoginNode")
public class PersistLoginNode extends AbstractAuthLoginFlowSupport {

    @Override
    protected AuthTokenEntity doApply(LoginCommandEntity requestParameter,
                                      DefaultAuthLoginFlowFactory.DynamicContext dynamicContext) {
        UserModel user = dynamicContext.getUser();
        log.info("登录流程编排完成. userId={} username={}", user.getUserId(), user.getUsername());

        // 结束节点：直接返回结果（get() 交回 defaultStrategyHandler）
        return dynamicContext.getAuthToken();
    }

    @Override
    public StrategyHandler<LoginCommandEntity, DefaultAuthLoginFlowFactory.DynamicContext, AuthTokenEntity> get(
            LoginCommandEntity requestParameter, DefaultAuthLoginFlowFactory.DynamicContext dynamicContext) {
        return defaultStrategyHandler;
    }

}
