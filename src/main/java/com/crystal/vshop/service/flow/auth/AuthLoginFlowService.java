package com.crystal.vshop.service.flow.auth;

import com.crystal.vshop.service.flow.IAuthLoginFlowService;
import com.crystal.vshop.service.flow.auth.factory.DefaultAuthLoginFlowFactory;
import com.crystal.vshop.model.auth.AuthTokenEntity;
import com.crystal.vshop.model.auth.LoginCommandEntity;
import com.crystal.vshop.common.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 认证登录流程编排服务
 * <p>
 * 只负责：工厂取流程入口 → 构建动态上下文 → 驱动策略树 → 异常统一收口（AppException 原样抛出）。
 */
@Slf4j
@Service
public class AuthLoginFlowService implements IAuthLoginFlowService {

    private final DefaultAuthLoginFlowFactory authLoginFlowFactory;

    public AuthLoginFlowService(DefaultAuthLoginFlowFactory authLoginFlowFactory) {
        this.authLoginFlowFactory = authLoginFlowFactory;
    }

    @Override
    public AuthTokenEntity login(LoginCommandEntity command) {
        try {
            // 1. 取流程入口（根节点）
            var strategyHandler = authLoginFlowFactory.strategyHandler();

            // 2. 构建动态上下文
            DefaultAuthLoginFlowFactory.DynamicContext dynamicContext =
                    new DefaultAuthLoginFlowFactory.DynamicContext();

            // 3. 驱动策略树：RootNode → VerifyCredential → CheckUserStatus → IssueToken → PersistLogin
            return strategyHandler.apply(command, dynamicContext);
        } catch (AppException e) {
            // 业务异常原样上抛，Trigger 统一转 Response
            throw e;
        } catch (Exception e) {
            log.error("登录流程编排异常. loginType={}", command.getLoginType(), e);
            throw new AppException("0001", "登录流程异常", e);
        }
    }

}
