package com.seckill.service;

import com.seckill.entity.SeckillActivity;
import com.seckill.entity.SeckillOrder;
import com.seckill.mq.SeckillMessage;
import com.seckill.mq.SeckillMessageProducer;
import com.seckill.repository.SeckillActivityRepository;
import com.seckill.repository.SeckillOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class SeckillService {

    private final SeckillActivityRepository activityRepository;
    private final SeckillOrderRepository orderRepository;
    private final RedisTemplate<String, Object> redisTemplate;
    private final RedissonClient redissonClient;
    private final DefaultRedisScript<Long> seckillScript;
    private final SeckillMessageProducer messageProducer;

    private static final String REDIS_KEY_PREFIX = "seckill";

    /**
     * 秒杀主流程：先检查Redis，失败则直接返回，成功则发送MQ消息
     */
    public String seckill(Long activityId, Long userId) {
        // 1. 检查活动是否在进行
        SeckillActivity activity = activityRepository.findActiveActivity(activityId, LocalDateTime.now());
        if (activity == null) {
            return "活动不存在或未开始";
        }

        // 2. 使用Lua脚本原子扣减Redis库存（防超卖 + 防重复）
        Long result = redisTemplate.execute(
            seckillScript,
            Collections.singletonList(REDIS_KEY_PREFIX),
            String.valueOf(activityId),
            String.valueOf(userId)
        );

        if (result == null || result == -1L) {
            return "活动不存在";
        } else if (result == -2L) {
            return "活动未开始或已结束";
        } else if (result == -3L) {
            return "您已抢购过该商品";
        } else if (result == 0L) {
            return "商品已抢光";
        }

        // 3. 库存扣减成功，发送消息到MQ进行异步下单
        SeckillMessage message = new SeckillMessage();
        message.setActivityId(activityId);
        message.setUserId(userId);
        message.setToken(UUID.randomUUID().toString());
        message.setTimestamp(System.currentTimeMillis());

        messageProducer.sendOrderMessage(message);

        return "抢购成功！订单处理中...";
    }

    /**
     * 同步下单（用于消息队列消费者）
     */
    @Transactional
    public void createOrderSync(Long activityId, Long userId) {
        // 使用分布式锁保证订单创建的原子性
        String lockKey = "order:lock:" + activityId + ":" + userId;
        RLock lock = redissonClient.getLock(lockKey);

        try {
            boolean acquired = lock.tryLock(5, 10, TimeUnit.SECONDS);
            if (!acquired) {
                log.warn("获取分布式锁失败，用户:{}, 活动:{}", userId, activityId);
                return;
            }

            SeckillActivity activity = activityRepository.findById(activityId).orElse(null);
            if (activity == null) {
                log.error("活动不存在:{}", activityId);
                return;
            }

            // 幂等性检查：防止重复下单
            if (orderRepository.existsByUserIdAndActivityId(userId, activityId)) {
                log.warn("重复订单，用户:{}, 活动:{}", userId, activityId);
                return;
            }

            // 扣减数据库库存
            int affectedRows = activityRepository.decreaseStock(activityId);
            if (affectedRows == 0) {
                log.warn("数据库库存不足，活动:{}", activityId);
                // 库存不足时，可以选择补偿或记录异常
                return;
            }

            // 创建订单
            SeckillOrder order = new SeckillOrder();
            order.setOrderNo(generateOrderNo());
            order.setUserId(userId);
            order.setActivityId(activityId);
            order.setProductId(activity.getProductId());
            order.setProductName(activity.getActivityName());
            order.setPrice(activity.getSeckillPrice());
            order.setQuantity(1);
            order.setStatus(0);

            orderRepository.save(order);
            log.info("订单创建成功，用户:{}, 订单号:{}", userId, order.getOrderNo());

        } catch (Exception e) {
            log.error("创建订单异常，用户:{}, 活动:{}, 错误:{}", userId, activityId, e.getMessage());
            throw new RuntimeException("订单创建失败", e);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 初始化Redis库存（活动预热）
     */
    public void initStock(Long activityId) {
        SeckillActivity activity = activityRepository.findById(activityId).orElse(null);
        if (activity != null) {
            String stockKey = REDIS_KEY_PREFIX + ":stock:" + activityId;
            String activityKey = REDIS_KEY_PREFIX + ":activity:" + activityId;

            redisTemplate.opsForValue().set(stockKey, activity.getStockCount());
            redisTemplate.opsForHash().put(activityKey, "status", activity.getStatus());
            redisTemplate.opsForHash().put(activityKey, "startTime", activity.getStartTime().toString());
            redisTemplate.opsForHash().put(activityKey, "endTime", activity.getEndTime().toString());

            log.info("Redis库存初始化完成，活动:{}, 库存:{}", activityId, activity.getStockCount());
        }
    }

    /**
     * 更新活动状态并同步到Redis
     */
    public void updateActivityStatus(Long activityId, Integer status) {
        activityRepository.findById(activityId).ifPresent(activity -> {
            activity.setStatus(status);
            activityRepository.save(activity);

            String activityKey = REDIS_KEY_PREFIX + ":activity:" + activityId;
            redisTemplate.opsForHash().put(activityKey, "status", status);
        });
    }

    /**
     * 获取活动当前库存（从Redis）
     */
    public Integer getStockCount(Long activityId) {
        String stockKey = REDIS_KEY_PREFIX + ":stock:" + activityId;
        Object stock = redisTemplate.opsForValue().get(stockKey);
        return stock != null ? Integer.parseInt(stock.toString()) : null;
    }

    private String generateOrderNo() {
        return "SK" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 8);
    }
}