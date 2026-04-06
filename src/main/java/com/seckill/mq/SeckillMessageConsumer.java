package com.seckill.mq;

import com.seckill.service.SeckillService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(
    topic = "seckill-order-topic",
    consumerGroup = "seckill-consumer-group",
    consumeThreadMin = 10,
    consumeThreadMax = 50
)
public class SeckillMessageConsumer implements RocketMQListener<SeckillMessage> {

    private final SeckillService seckillService;

    @Override
    public void onMessage(SeckillMessage message) {
        log.info("收到秒杀消息, activityId:{}, userId:{}", message.getActivityId(), message.getUserId());

        try {
            // 幂等性检查
            String token = message.getActivityId() + ":" + message.getUserId();
            // 可以使用Redis Setnx做幂等控制

            // 处理订单
            seckillService.createOrderSync(message.getActivityId(), message.getUserId());

            log.info("订单处理完成, activityId:{}, userId:{}", message.getActivityId(), message.getUserId());
        } catch (Exception e) {
            log.error("处理秒杀消息异常, activityId:{}, userId:{}, error:{}",
                message.getActivityId(), message.getUserId(), e.getMessage());

            // 消息重试机制：可以将失败消息发送到重试队列
            // 这里简单处理，实际应该结合死信队列
        }
    }
}