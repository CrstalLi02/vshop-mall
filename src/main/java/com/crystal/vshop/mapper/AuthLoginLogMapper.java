package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.AuthLoginLogPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 登录日志 DAO
 */
@Mapper
public interface AuthLoginLogMapper {

    /** 写入登录日志 */
    void insert(AuthLoginLogPO authLoginLogPO);

}
