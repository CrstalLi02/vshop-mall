package com.crystal.vshop.common;

/**
 * 认证上下文（ThreadLocal）
 * <p>
 * 由 controller 层鉴权拦截器在请求入口写入 userId，供后续 case/service 层
 * 做用户隔离与资源归属校验（替代前端直传 userId 的不可信来源）。
 * 请求结束必须调用 remove() 防止线程池复用导致的上下文泄漏。
 */
public final class AuthContext {

    private AuthContext() {
    }

    private static final ThreadLocal<String> USER_ID = new ThreadLocal<>();

    public static void setUserId(String userId) {
        USER_ID.set(userId);
    }

    public static String getUserId() {
        return USER_ID.get();
    }

    public static void remove() {
        USER_ID.remove();
    }

}
