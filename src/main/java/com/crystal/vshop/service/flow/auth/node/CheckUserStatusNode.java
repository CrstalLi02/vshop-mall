package com.crystal.vshop.service.flow.auth.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.auth.AbstractAuthLoginFlowSupport;
import com.crystal.vshop.service.flow.auth.factory.DefaultAuthLoginFlowFactory;
import com.crystal.vshop.model.auth.UserModel;
import com.crystal.vshop.model.auth.AuthTokenEntity;
import com.crystal.vshop.model.auth.LoginCommandEntity;
import com.crystal.vshop.model.auth.vo.UserStatusEnumVO;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 用户状态检查节点 —— 凭据通过后再校验账号可用性
 */
@Slf4j
@Service("authLoginCheckUserStatusNode")
public class CheckUserStatusNode extends AbstractAuthLoginFlowSupport {

    @Resource(name = "authLoginIssueTokenNode")
    private IssueTokenNode issueTokenNode;

    @Override
    protected AuthTokenEntity doApply(LoginCommandEntity requestParameter,
                                      DefaultAuthLoginFlowFactory.DynamicContext dynamicContext) throws Exception {
        UserModel user = dynamicContext.getUser();
        if (!Objects.equals(UserStatusEnumVO.NORMAL, user.getStatus())) {
            log.warn("账号状态异常，拒绝登录. userId={} status={}", user.getUserId(), user.getStatus());
            throw new AppException(ResponseCode.AUTH_USER_DISABLED.getCode(), ResponseCode.AUTH_USER_DISABLED.getInfo());
        }

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<LoginCommandEntity, DefaultAuthLoginFlowFactory.DynamicContext, AuthTokenEntity> get(
            LoginCommandEntity requestParameter, DefaultAuthLoginFlowFactory.DynamicContext dynamicContext) {
        return issueTokenNode;
    }

}
