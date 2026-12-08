package com.crystal.vshop.repository.impl;

import com.crystal.vshop.repository.auth.IUserRepository;
import com.crystal.vshop.model.auth.UserModel;
import com.crystal.vshop.model.auth.vo.UserStatusEnumVO;
import com.crystal.vshop.mapper.UserMapper;
import com.crystal.vshop.mapper.UserSocialBindingMapper;
import com.crystal.vshop.entity.UserPO;
import com.crystal.vshop.entity.UserSocialBindingPO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

/**
 * 用户repository 实现（PO ↔ Entity 手写 builder 转换）
 */
@Slf4j
@Repository
public class UserRepository implements IUserRepository {

    @Resource
    private UserMapper userMapper;

    @Resource
    private UserSocialBindingMapper userSocialBindingMapper;

    @Override
    public UserModel queryByUsername(String username) {
        UserPO userPO = userMapper.queryByUsername(username);
        return toModel(userPO);
    }

    @Override
    public UserModel queryByPhone(String phone) {
        return toModel(userMapper.queryByPhone(phone));
    }

    @Override
    public UserModel queryByUserId(String userId) {
        return toModel(userMapper.queryByUserId(userId));
    }

    @Override
    public UserModel queryBySocialOpenId(String platform, String openId) {
        // 绑定表查业务用户ID → 用户表查模型
        UserSocialBindingPO bindingPO = userSocialBindingMapper.queryByPlatformAndOpenId(platform, openId);
        if (bindingPO == null) {
            return null;
        }
        return toModel(userMapper.queryByUserId(bindingPO.getUserId()));
    }

    @Override
    public String createUser(UserModel user) {
        UserPO userPO = UserPO.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .password(user.getPassword())
                .phone(user.getPhone())
                .nickname(user.getNickname())
                .status(user.getStatus().getCode())
                .build();
        userMapper.insert(userPO);
        return user.getUserId();
    }

    @Override
    public void bindSocialAccount(String userId, String platform, String openId) {
        try {
            userSocialBindingMapper.insert(UserSocialBindingPO.builder()
                    .userId(userId)
                    .platform(platform)
                    .openId(openId)
                    .build());
            log.info("社交账号绑定成功. userId={} platform={} openId={}", userId, platform, openId);
        } catch (DuplicateKeyException e) {
            // platform + open_id 唯一约束冲突视为重复绑定，幂等放行
            log.info("社交账号已绑定，幂等跳过. userId={} platform={} openId={}", userId, platform, openId);
        }
    }

    // ---------------- 内部转换 ----------------

    private UserModel toModel(UserPO userPO) {
        if (userPO == null) {
            return null;
        }
        return UserModel.builder()
                .id(userPO.getId())
                .userId(userPO.getUserId())
                .username(userPO.getUsername())
                .password(userPO.getPassword())
                .phone(userPO.getPhone())
                .nickname(userPO.getNickname())
                .status(UserStatusEnumVO.valueOfCode(userPO.getStatus()))
                .build();
    }

}
