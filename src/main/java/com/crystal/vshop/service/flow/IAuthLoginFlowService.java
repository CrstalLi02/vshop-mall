package com.crystal.vshop.service.flow;

import com.crystal.vshop.model.auth.AuthTokenEntity;
import com.crystal.vshop.model.auth.LoginCommandEntity;

/**
 * 认证登录流程服务接口（定义在 cases 根包，脚手架标准命名）
 */
public interface IAuthLoginFlowService {

    /**
     * 统一登录：策略树编排（校验凭据 → 状态检查 → 签发令牌 → 写登录态/日志）
     *
     * @return 双令牌
     */
    AuthTokenEntity login(LoginCommandEntity command);

}
