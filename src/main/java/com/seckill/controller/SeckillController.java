package com.seckill.controller;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.seckill.dto.SeckillRequest;
import com.seckill.dto.SeckillResult;
import com.seckill.service.SeckillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/seckill")
@RequiredArgsConstructor
public class SeckillController {

    private final SeckillService seckillService;

    /**
     * 秒杀接口 - 使用Sentinel限流
     */
    @PostMapping("/start")
    @SentinelResource(value = "seckill", blockHandler = "seckillBlockHandler")
    public SeckillResult<String> seckill(@Valid @RequestBody SeckillRequest request) {
        log.info("收到秒杀请求，用户:{}, 活动:{}", request.getUserId(), request.getActivityId());

        String result = seckillService.seckill(request.getActivityId(), request.getUserId());

        if (result.contains("成功")) {
            return SeckillResult.success(result);
        } else {
            return SeckillResult.error(result);
        }
    }

    /**
     * 限流降级处理
     */
    public SeckillResult<String> seckillBlockHandler(SeckillRequest request, Exception e) {
        return SeckillResult.error(429, "系统繁忙，请稍后再试");
    }

    /**
     * 初始化活动库存到Redis（活动开始前预热）
     */
    @PostMapping("/init/{activityId}")
    public SeckillResult<String> initStock(@PathVariable Long activityId) {
        seckillService.initStock(activityId);
        return SeckillResult.success("库存初始化成功");
    }

    /**
     * 更新活动状态
     */
    @PostMapping("/activity/status")
    public SeckillResult<String> updateActivityStatus(
            @RequestParam Long activityId,
            @RequestParam Integer status) {
        seckillService.updateActivityStatus(activityId, status);
        return SeckillResult.success("状态更新成功");
    }
}