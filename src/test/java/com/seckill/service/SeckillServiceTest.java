package com.seckill.service;

import com.seckill.entity.SeckillActivity;
import com.seckill.entity.SeckillOrder;
import com.seckill.mq.SeckillMessageProducer;
import com.seckill.repository.SeckillActivityRepository;
import com.seckill.repository.SeckillOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SeckillServiceTest {

    @Mock
    private SeckillActivityRepository activityRepository;

    @Mock
    private SeckillOrderRepository orderRepository;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private RedissonClient redissonClient;

    @Mock
    private DefaultRedisScript<Long> seckillScript;

    @Mock
    private SeckillMessageProducer messageProducer;

    @InjectMocks
    private SeckillService seckillService;

    private SeckillActivity testActivity;

    @BeforeEach
    void setUp() {
        testActivity = new SeckillActivity();
        testActivity.setId(1L);
        testActivity.setActivityName("测试秒杀活动");
        testActivity.setProductId(1001L);
        testActivity.setOriginalPrice(new BigDecimal("8999.00"));
        testActivity.setSeckillPrice(new BigDecimal("6999.00"));
        testActivity.setStockCount(100);
        testActivity.setStartTime(LocalDateTime.now().minusMinutes(10));
        testActivity.setEndTime(LocalDateTime.now().plusHours(1));
        testActivity.setStatus(1);
    }

    @Test
    void testSeckill_Success() {
        // given
        when(activityRepository.findActiveActivity(eq(1L), any(LocalDateTime.class)))
            .thenReturn(testActivity);
        when(redisTemplate.execute(eq(seckillScript), anyList(), eq("1"), eq("1001")))
            .thenReturn(1L);

        // when
        String result = seckillService.seckill(1L, 1001L);

        // then
        assertTrue(result.contains("成功"));
        verify(messageProducer).sendOrderMessage(any(SeckillMessage.class));
    }

    @Test
    void testSeckill_ActivityNotFound() {
        // given
        when(activityRepository.findActiveActivity(anyLong(), any(LocalDateTime.class)))
            .thenReturn(null);

        // when
        String result = seckillService.seckill(1L, 1001L);

        // then
        assertEquals("活动不存在或未开始", result);
        verify(messageProducer, never()).sendOrderMessage(any());
    }

    @Test
    void testSeckill_ActivityNotStarted() {
        // given
        when(activityRepository.findActiveActivity(eq(1L), any(LocalDateTime.class)))
            .thenReturn(testActivity);
        when(redisTemplate.execute(eq(seckillScript), anyList(), anyString(), anyString()))
            .thenReturn(-2L);

        // when
        String result = seckillService.seckill(1L, 1001L);

        // then
        assertEquals("活动未开始或已结束", result);
    }

    @Test
    void testSeckill_AlreadyPurchased() {
        // given
        when(activityRepository.findActiveActivity(eq(1L), any(LocalDateTime.class)))
            .thenReturn(testActivity);
        when(redisTemplate.execute(eq(seckillScript), anyList(), anyString(), anyString()))
            .thenReturn(-3L);

        // when
        String result = seckillService.seckill(1L, 1001L);

        // then
        assertEquals("您已抢购过该商品", result);
    }

    @Test
    void testSeckill_OutOfStock() {
        // given
        when(activityRepository.findActiveActivity(eq(1L), any(LocalDateTime.class)))
            .thenReturn(testActivity);
        when(redisTemplate.execute(eq(seckillScript), anyList(), anyString(), anyString()))
            .thenReturn(0L);

        // when
        String result = seckillService.seckill(1L, 1001L);

        // then
        assertEquals("商品已抢光", result);
    }

    @Test
    void testInitStock() {
        // given
        when(activityRepository.findById(1L)).thenReturn(Optional.of(testActivity));

        // when
        seckillService.initStock(1L);

        // then
        verify(redisTemplate).opsForValue().set("seckill:stock:1", 100);
    }

    @Test
    void testGetStockCount() {
        // given
        ValueOperations<String, Object> valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("seckill:stock:1")).thenReturn(50);

        // when
        Integer stock = seckillService.getStockCount(1L);

        // then
        assertEquals(50, stock);
    }

    @Test
    void testUpdateActivityStatus() {
        // given
        when(activityRepository.findById(1L)).thenReturn(Optional.of(testActivity));
        when(activityRepository.save(any())).thenReturn(testActivity);

        // when
        seckillService.updateActivityStatus(1L, 2);

        // then
        verify(activityRepository).save(argThat(activity ->
            activity.getStatus() == 2
        ));
        verify(redisTemplate).opsForHash().put("seckill:activity:1", "status", 2);
    }
}