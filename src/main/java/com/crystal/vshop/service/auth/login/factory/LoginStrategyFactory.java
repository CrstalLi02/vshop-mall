package com.crystal.vshop.service.auth.login.factory;

import com.crystal.vshop.model.auth.UserModel;
import com.crystal.vshop.model.auth.LoginCommandEntity;
import com.crystal.vshop.model.auth.vo.LoginTypeEnumVO;
import com.crystal.vshop.service.auth.login.strategy.AbstractLoginStrategy;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 登录策略工厂（Map 收集，零硬编码注册）
 * <p>
 * 构造器注入全部 AbstractLoginStrategy，按 {@code loginType()} 归集；
 * 新增登录方式 = 新增一个策略 @Component，本工厂零改动。
 */
@Slf4j
@Service
public class LoginStrategyFactory {

    /** 登录方式 → 策略（EnumMap 保序，线程安全只读） */
    private final Map<LoginTypeEnumVO, AbstractLoginStrategy> strategyMap;

    public LoginStrategyFactory(List<AbstractLoginStrategy> strategies) {
        this.strategyMap = strategies.stream()
                .collect(Collectors.toMap(
                        AbstractLoginStrategy::loginType,
                        Function.identity(),
                        (a, b) -> a,
                        () -> new EnumMap<>(LoginTypeEnumVO.class)));
        log.info("登录策略工厂装配完成. strategies={}", strategyMap.keySet());
    }

    /**
     * 按登录方式路由策略
     */
    public AbstractLoginStrategy getStrategy(LoginTypeEnumVO loginType) {
        AbstractLoginStrategy strategy = strategyMap.get(loginType);
        if (strategy == null) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "不支持的登录方式：" + loginType);
        }
        return strategy;
    }

    /**
     * 供策略树节点统一入口（与 wrench StrategyHandler 语义对齐，避免节点直接依赖具体策略）
     */
    public UserModel apply(LoginTypeEnumVO loginType, LoginCommandEntity command) {
        return getStrategy(loginType).verify(command);
    }

}
