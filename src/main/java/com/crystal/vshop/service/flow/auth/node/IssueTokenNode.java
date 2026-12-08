package com.crystal.vshop.service.flow.auth.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.auth.AbstractAuthLoginFlowSupport;
import com.crystal.vshop.service.flow.auth.factory.DefaultAuthLoginFlowFactory;
import com.crystal.vshop.model.auth.UserModel;
import com.crystal.vshop.model.auth.AuthTokenEntity;
import com.crystal.vshop.model.auth.LoginCommandEntity;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 令牌签发节点 —— 签发双令牌并写入 Redis 登录态
 */
@Slf4j
@Service("authLoginIssueTokenNode")
public class IssueTokenNode extends AbstractAuthLoginFlowSupport {

    @Resource(name = "authLoginPersistLoginNode")
    private PersistLoginNode persistLoginNode;

    @Override
    protected AuthTokenEntity doApply(LoginCommandEntity requestParameter,
                                      DefaultAuthLoginFlowFactory.DynamicContext dynamicContext) throws Exception {
        UserModel user = dynamicContext.getUser();
        AuthTokenEntity authToken = authService.issueToken(user);
        dynamicContext.setAuthToken(authToken);
        log.info("令牌签发完成. userId={}", user.getUserId());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<LoginCommandEntity, DefaultAuthLoginFlowFactory.DynamicContext, AuthTokenEntity> get(
            LoginCommandEntity requestParameter, DefaultAuthLoginFlowFactory.DynamicContext dynamicContext) {
        return persistLoginNode;
    }

}
