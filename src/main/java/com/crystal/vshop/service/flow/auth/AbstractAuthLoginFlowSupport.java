package com.crystal.vshop.service.flow.auth;

import cn.bugstack.wrench.design.framework.tree.AbstractMultiThreadStrategyRouter;
import com.crystal.vshop.service.flow.auth.factory.DefaultAuthLoginFlowFactory;
import com.crystal.vshop.model.auth.UserModel;
import com.crystal.vshop.model.auth.AuthTokenEntity;
import com.crystal.vshop.model.auth.LoginCommandEntity;
import com.crystal.vshop.service.auth.IAuthService;
import jakarta.annotation.Resource;

/**
 * 认证登录流程节点抽象骨架
 * <p>
 * 承接 wrench 策略树编排（AbstractMultiThreadStrategyRouter）：
 * 统一持有各节点共用的业务服务，具体节点继承本类，
 * 在 doApply 中调用业务能力、在 get 中路由下一节点。
 */
public abstract class AbstractAuthLoginFlowSupport extends
        AbstractMultiThreadStrategyRouter<LoginCommandEntity, DefaultAuthLoginFlowFactory.DynamicContext, AuthTokenEntity> {

    /** 认证业务服务（策略路由/签发令牌/校验访问令牌） */
    @Resource
    protected IAuthService authService;

    @Override
    protected void multiThread(LoginCommandEntity requestParameter,
                               DefaultAuthLoginFlowFactory.DynamicContext dynamicContext) {
        // 本流程为串行编排，无并行分支
    }

}
