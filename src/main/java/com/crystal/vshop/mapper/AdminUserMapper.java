package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.AdminUserPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 管理后台账号 DAO（admin_user）
 */
@Mapper
public interface AdminUserMapper {

    /** 按登录名查询 */
    AdminUserPO queryByUsername(@Param("username") String username);

    /** 全量账号列表（创建时间倒序，管理侧账号管理） */
    List<AdminUserPO> queryAll();

    /** 新增管理账号 */
    void insert(AdminUserPO adminUserPO);

    /** 更新密码密文（BCrypt） */
    int updatePassword(@Param("username") String username, @Param("password") String password);

    /** 更新账号状态（ENABLE/DISABLE） */
    int updateStatus(@Param("username") String username, @Param("status") String status);

}
