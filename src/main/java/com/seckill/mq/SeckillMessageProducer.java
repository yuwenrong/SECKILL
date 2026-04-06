package com.seckill.mq;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SeckillMessageProducer {

    private final RocketMQTemplate rocketMQTemplate;

    private static final String TOPIC = "seckill-order-topic";

    /**
     * 发送秒杀订单消息
     */
    public void sendOrderMessage(SeckillMessage message) {
        try {
            rocketMQTemplate.asyncSend(TOPIC, message, new org.apache.rocketmq.spring.core.SendCallback() {
                @Override
                public void onSuccess(org.apache.rocketmq.client.producer.SendResult sendResult) {
                    log.info("消息发送成功, messageId:{}, activityId:{}, userId:{}",
                        sendResult.getMsgId(), message.getActivityId(), message.getUserId());
                }

                @Override
                public void onException(Throwable e) {
                    log.error("消息发送失败, activityId:{}, userId:{}, error:{}",
                        message.getActivityId(), message.getUserId(), e.getMessage());
                }
            });
        } catch (Exception e) {
            log.error("发送消息异常:{}", e.getMessage());
        }
    }

    /**
     * 发送延迟消息（用于订单超时取消）
     */
    public void sendDelayMessage(SeckillMessage message, long delayLevel) {
        try {
            rocketMQTemplate.asyncSend(TOPIC, message, new org.apache.rocketmq.spring.core.SendCallback() {
                @Override
                public void onSuccess(org.apache.rocketmq.client.producer.SendResult sendResult) {
                    log.info("延迟消息发送成功, messageId:{}", sendResult.getMsgId());
                }

                @Override
                public void onException(Throwable e) {
                    log.error("延迟消息发送失败:{}", e.getMessage());
                }
            });
        } catch (Exception e) {
            log.error("发送延迟消息异常:{}", e.getMessage());
        }
    }
}