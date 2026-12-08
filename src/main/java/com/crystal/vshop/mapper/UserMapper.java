package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.UserPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户 DAO
 */
@Mapper
public interface UserMapper {

    /** 按用户名查询 */
    UserPO queryByUsername(String username);

    /** 按手机号查询 */
    UserPO queryByPhone(String phone);

    /** 按业务用户ID查询 */
    UserPO queryByUserId(String userId);

    /** 新增用户 */
    void insert(UserPO userPO);

    /** 用户总数（管理侧经营统计） */
    long countUsers();

}
