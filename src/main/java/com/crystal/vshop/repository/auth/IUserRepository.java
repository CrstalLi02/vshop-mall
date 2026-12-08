package com.crystal.vshop.repository.auth;

import com.crystal.vshop.model.auth.UserModel;

/**
 * 用户repository 接口（domain 定义、infrastructure 实现，缓存优先）
 */
public interface IUserRepository {

    /**
     * 按登录名查询用户模型
     *
     * @return 用户模型，不存在返回 null
     */
    UserModel queryByUsername(String username);

    /**
     * 按手机号查询用户模型
     *
     * @return 用户模型，不存在返回 null
     */
    UserModel queryByPhone(String phone);

    /**
     * 按业务用户ID查询用户模型
     *
     * @return 用户模型，不存在返回 null
     */
    UserModel queryByUserId(String userId);

    /**
     * 按社交平台唯一标识查询用户模型
     *
     * @param platform 平台标识
     * @param openId   平台内唯一标识
     * @return 用户模型，不存在或未绑定返回 null
     */
    UserModel queryBySocialOpenId(String platform, String openId);

    /**
     * 创建用户
     *
     * @param user 用户模型（password 已 BCrypt 加密）
     * @return 业务用户ID
     */
    String createUser(UserModel user);

    /**
     * 绑定社交账号
     *
     * @param userId  业务用户ID
     * @param platform 平台标识
     * @param openId  平台内唯一标识
     */
    void bindSocialAccount(String userId, String platform, String openId);

}
