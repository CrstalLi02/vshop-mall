package com.crystal.vshop.integration.redis;

import org.redisson.api.*;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Redis 服务接口（参考 group-buy-market IRedisService 统一封装）
 * <p>
 * 统一收口 Redis 读写/锁/队列/集合等能力，业务侧依赖本接口而非具体客户端；
 * 实现由 RedissonService 提供。
 */
public interface IRedisService {

    /**
     * 设置指定 key 的值
     *
     * @param key   键
     * @param value 值
     */
    <T> void setValue(String key, T value);

    /**
     * 设置指定 key 的值（带过期时间）
     *
     * @param key     键
     * @param value   值
     * @param expired 过期时间（毫秒）
     */
    <T> void setValue(String key, T value, long expired);

    /**
     * 获取指定 key 的值
     *
     * @param key 键
     * @return 值
     */
    <T> T getValue(String key);

    /**
     * 获取队列
     */
    <T> RQueue<T> getQueue(String key);

    /**
     * 获取阻塞队列
     */
    <T> RBlockingQueue<T> getBlockingQueue(String key);

    /**
     * 获取延迟队列
     */
    <T> RDelayedQueue<T> getDelayedQueue(RBlockingQueue<T> rBlockingQueue);

    /**
     * 设置 AtomicLong 的值
     */
    void setAtomicLong(String key, long value);

    /**
     * 获取 AtomicLong 的值
     */
    Long getAtomicLong(String key);

    /**
     * 自增 Key 的值；1、2、3、4
     */
    long incr(String key);

    /**
     * 指定步长自增 Key 的值
     */
    long incrBy(String key, long delta);

    /**
     * 自减 Key 的值
     */
    long decr(String key);

    /**
     * 指定步长自减 Key 的值
     */
    long decrBy(String key, long delta);

    /**
     * 移除指定 key 的值
     */
    void remove(String key);

    /**
     * 判断指定 key 的值是否存在
     */
    boolean isExists(String key);

    /**
     * 将指定的值添加到集合中
     */
    void addToSet(String key, String value);

    /**
     * 判断指定的值是否是集合的成员
     */
    boolean isSetMember(String key, String value);

    /**
     * 将指定的值添加到列表中
     */
    void addToList(String key, String value);

    /**
     * 获取列表中指定索引的值
     */
    String getFromList(String key, int index);

    /**
     * 获取 Map
     */
    <K, V> RMap<K, V> getMap(String key);

    /**
     * 将指定的键值对添加到哈希表中
     */
    void addToMap(String key, String field, String value);

    /**
     * 获取哈希表中指定字段的值
     */
    String getFromMap(String key, String field);

    /**
     * 将指定的值添加到有序集合中
     */
    void addToSortedSet(String key, String value);

    /**
     * 执行 Lua 脚本（原子操作，如库存扣减）
     *
     * @param luaScript Lua 脚本
     * @param keys      KEYS 参数
     * @param args      ARGV 参数
     * @return 脚本返回值
     */
    Long eval(String luaScript, List<String> keys, List<String> args);

    /**
     * 获取 Redis 锁（可重入锁）
     */
    RLock getLock(String key);

    /**
     * 获取 Redis 锁（公平锁）
     */
    RLock getFairLock(String key);

    /**
     * 获取 Redis 锁（读写锁）
     */
    RReadWriteLock getReadWriteLock(String key);

    /**
     * 获取 Redis 信号量
     */
    RSemaphore getSemaphore(String key);

    /**
     * 获取 Redis 过期信号量
     */
    RPermitExpirableSemaphore getPermitExpirableSemaphore(String key);

    /**
     * 闭锁
     */
    RCountDownLatch getCountDownLatch(String key);

    /**
     * 布隆过滤器
     */
    <T> RBloomFilter<T> getBloomFilter(String key);

    /**
     * 不存在时设置（分布式 setnx 语义）
     */
    Boolean setNx(String key);

    /**
     * 不存在时设置并带过期时间（分布式锁简易语义）
     */
    Boolean setNx(String key, long expired, TimeUnit timeUnit);

    /**
     * 设置指定 key 的过期时间（已有 key 的续期/窗口场景）
     *
     * @param key       键
     * @param timeToLive 存活时长
     * @param timeUnit  时长单位
     * @return 是否设置成功
     */
    boolean expire(String key, long timeToLive, TimeUnit timeUnit);

    /**
     * 获取指定 key 的剩余存活时间
     *
     * @param key      键
     * @param timeUnit 返回值单位
     * @return 剩余存活时间；key 不存在返回 -2，key 存在但未设置过期返回 -1
     */
    long getExpire(String key, TimeUnit timeUnit);

    /**
     * 获取位图
     */
    RBitSet getBitSet(String key);

}
