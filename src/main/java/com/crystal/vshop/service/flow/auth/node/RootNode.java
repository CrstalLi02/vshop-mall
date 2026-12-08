package com.crystal.vshop.service.flow.auth.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.auth.AbstractAuthLoginFlowSupport;
import com.crystal.vshop.service.flow.auth.factory.DefaultAuthLoginFlowFactory;
import com.crystal.vshop.model.auth.AuthTokenEntity;
import com.crystal.vshop.model.auth.LoginCommandEntity;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 根节点 —— 登录流程流程入口
 */
@Slf4j
@Service("authLoginRootNode")
public class RootNode extends AbstractAuthLoginFlowSupport {

    @Resource(name = "authLoginVerifyCredentialNode")
    private VerifyCredentialNode verifyCredentialNode;

    @Override
    protected AuthTokenEntity doApply(LoginCommandEntity requestParameter,
                                      DefaultAuthLoginFlowFactory.DynamicContext dynamicContext) throws Exception {
        log.info("认证登录编排 RootNode. loginType={} ip={}", requestParameter.getLoginType(), requestParameter.getIp());
        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<LoginCommandEntity, DefaultAuthLoginFlowFactory.DynamicContext, AuthTokenEntity> get(
            LoginCommandEntity requestParameter, DefaultAuthLoginFlowFactory.DynamicContext dynamicContext) {
        return verifyCredentialNode;
    }

}
