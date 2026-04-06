package com.seckill.config;

import org.springframework.context.annotation.Configuration;

@Configuration
public class SentinelConfig {
    // Sentinel 配置
    // BlockExceptionHandler 在 sentinel-spring-webmvc-adapter 1.8.8 中仍使用 javax.servlet
    // 与 Spring Boot 3 (使用 jakarta.servlet) 不兼容，暂时注释
    // 如需限流功能，可考虑升级到支持 Jakarta EE 的版本或使用其他限流方案
}