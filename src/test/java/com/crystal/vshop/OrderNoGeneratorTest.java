package com.crystal.vshop;

import com.crystal.vshop.integration.trade.IOrderNoGeneratorAdapter;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import jakarta.annotation.Resource;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Redis 号段发号器集成测试（真实 Redis）
 * <p>
 * 覆盖 ⑥ 撞号风险修复：多线程并发发号 500 次断言全局唯一 + 格式正确。
 */
@Slf4j
@RunWith(SpringRunner.class)
@SpringBootTest
public class OrderNoGeneratorTest {

    @Resource
    private IOrderNoGeneratorAdapter orderNoGeneratorAdapter;

    @Test
    public void testFormat() {
        String orderNo = orderNoGeneratorAdapter.nextOrderNo();
        log.info("发号结果: {}", orderNo);
        assertTrue("单号须以 T 开头: " + orderNo, orderNo.matches("^T\\d{8}\\d{6}$"));
    }

    @Test
    public void testConcurrentUnique() throws InterruptedException {
        int threads = 8;
        int perThread = 500;
        ConcurrentLinkedQueue<String> orderNos = new ConcurrentLinkedQueue<>();
        CountDownLatch latch = new CountDownLatch(threads);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        for (int t = 0; t < threads; t++) {
            pool.submit(() -> {
                try {
                    for (int i = 0; i < perThread; i++) {
                        orderNos.add(orderNoGeneratorAdapter.nextOrderNo());
                    }
                } finally {
                    latch.countDown();
                }
            });
        }
        assertTrue("并发发号超时", latch.await(60, TimeUnit.SECONDS));
        pool.shutdown();

        // 全量去重断言（撞号即 Redis 号段失效）
        Set<String> unique = new HashSet<>(orderNos);
        assertEquals("发号总数不符", threads * perThread, orderNos.size());
        assertEquals("存在撞号（重复单号）", threads * perThread, unique.size());
        log.info("并发发号验证通过. total={} unique={}", orderNos.size(), unique.size());
    }

}
