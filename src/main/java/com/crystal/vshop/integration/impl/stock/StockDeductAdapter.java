package com.crystal.vshop.integration.impl.stock;

import com.crystal.vshop.integration.product.IStockDeductAdapter;
import com.crystal.vshop.mapper.ProductSkuMapper;
import com.crystal.vshop.entity.ProductSkuPO;
import com.crystal.vshop.integration.redis.IRedisService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 库存扣减端口实现（两级库存控制，经 IRedisService 统一封装，底层 Redisson）
 * <p>
 * Redis Lua 原子预扣快速拒绝超量请求（缓存未预热时自动以 DB 库存回源预热），
 * DB 权威扣减（stock >= count 条件更新）在订单repository落单事务内兜底防超卖。
 */
@Slf4j
@Component
public class StockDeductAdapter implements IStockDeductAdapter {

    private static final String KEY_STOCK = "trade:stock:%d";

    private static final String DEDUCT_SCRIPT =
            "local stock = redis.call('GET', KEYS[1]) "
                    + "if not stock then return -2 end "                     // -2 缓存未预热
                    + "if tonumber(stock) < tonumber(ARGV[1]) then return -1 end " // -1 库存不足
                    + "return redis.call('DECRBY', KEYS[1], ARGV[1])";

    @Resource
    private IRedisService redisService;

    @Resource
    private ProductSkuMapper productSkuMapper;

    @Override
    public boolean preDeduct(Long skuId, int count) {
        int result = deduct(skuId, count);
        if (result >= 0) {
            return true;
        }
        if (result == -2) {
            // 缓存未预热：以 DB 真实库存回源后再扣
            Integer stock = queryStock(skuId);
            if (stock == null || stock < count) {
                return false;
            }
            warmUp(skuId, stock);
            return deduct(skuId, count) >= 0;
        }
        return false;
    }

    @Override
    public void restore(Long skuId, int count) {
        redisService.incrBy(stockKey(skuId), count);
        productSkuMapper.restoreStock(skuId, count);
        log.info("库存回补完成. skuId={} count={}", skuId, count);
    }

    @Override
    public void restoreRedisOnly(Long skuId, int count) {
        redisService.incrBy(stockKey(skuId), count);
        log.info("Redis 预扣额回补完成（DB 未扣不回补）. skuId={} count={}", skuId, count);
    }

    /**
     * Lua 脚本原子预扣（库存不足返回 -1 不落 Key，防超卖的第一道闸）
     *
     * @return 1 成功 / -1 不足 / -2 未预热
     */
    private int deduct(Long skuId, int count) {
        Long result = redisService.eval(DEDUCT_SCRIPT,
                List.of(stockKey(skuId)), List.of(String.valueOf(count)));
        return result == null ? -2 : result.intValue();
    }

    /**
     * 预热库存缓存（商品上架/缓存未命中时）
     */
    private void warmUp(Long skuId, int stock) {
        redisService.setValue(stockKey(skuId), String.valueOf(stock));
    }

    private Integer queryStock(Long skuId) {
        ProductSkuPO skuPO = productSkuMapper.queryById(skuId);
        return skuPO == null ? null : skuPO.getStock();
    }

    private String stockKey(Long skuId) {
        return String.format(KEY_STOCK, skuId);
    }

}
