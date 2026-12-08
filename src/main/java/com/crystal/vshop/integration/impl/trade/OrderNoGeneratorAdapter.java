package com.crystal.vshop.integration.impl.trade;

import com.crystal.vshop.integration.trade.IOrderNoGeneratorAdapter;
import com.crystal.vshop.integration.redis.IRedisService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.TimeUnit;

/**
 * 订单号生成端口实现（Redis 号段发号器，对齐 ruoyi Redis 号段生成器思路）
 * <p>
 * 以 Redis INCR 维护「按天递增」全局序列：多实例共享同一 key，天然规避
 * 「时间戳 + 随机数」方案的多实例撞号风险；key 按天切换并 48h 过期自清理。
 * 订单表 order_no 唯一索引为最后兜底。单日序列上限 999999（可扩位/批量号段扩展）。
 */
@Slf4j
@Component
public class OrderNoGeneratorAdapter implements IOrderNoGeneratorAdapter {

    private static final String SEQ_KEY_PREFIX = "trade:order:no:seg:";
    private static final String ORDER_NO_PREFIX = "T";
    /** 序号 key 过期时间（秒）：2 天，覆盖跨日边界自清理 */
    private static final long SEQ_KEY_EXPIRE_SECONDS = 48 * 3600L;

    @Resource
    private IRedisService redisService;

    @Override
    public String nextOrderNo() {
        return nextNo(ORDER_NO_PREFIX);
    }

    @Override
    public String nextNo(String prefix) {
        String date = new SimpleDateFormat("yyyyMMdd").format(new Date());
        String seqKey = SEQ_KEY_PREFIX + date;

        long seq = redisService.incr(seqKey);
        if (seq == 1) {
            // 首个序列号产生时设置过期，避免残留 key
            redisService.expire(seqKey, SEQ_KEY_EXPIRE_SECONDS, TimeUnit.SECONDS);
        }

        String orderNo = prefix + date + String.format("%06d", seq);
        log.debug("订单号段发号. seqKey={} seq={} orderNo={}", seqKey, seq, orderNo);
        return orderNo;
    }

}
