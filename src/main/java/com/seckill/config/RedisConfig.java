package com.seckill.config;

import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());
        return template;
    }

    @Bean
    public RedissonClient redissonClient() {
        Config config = new Config();
        config.useSingleServer()
              .setAddress("redis://localhost:6379")
              .setConnectionMinimumIdleSize(10)
              .setConnectionPoolSize(50)
              .setIdleConnectionTimeout(10000)
              .setConnectTimeout(10000)
              .setTimeout(3000);
        return Redisson.create(config);
    }

    /**
     * Lua脚本：原子性扣减库存
     * 返回值：1-成功 0-库存不足 -1-活动不存在
     */
    @Bean
    public DefaultRedisScript<Long> seckillScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(
            "local stockKey = KEYS[1] .. ':stock:' .. ARGV[1] " ..
            "local userKey = KEYS[1] .. ':user:' .. ARGV[1] " ..
            "local activityKey = KEYS[1] .. ':activity:' .. ARGV[1] " ..
            "local userId = ARGV[2] " ..
            "local activityId = ARGV[1] " ..
            " " ..
            "local activity = redis.call('HMGET', activityKey, 'status', 'startTime', 'endTime') " ..
            "if not activity[1] then " ..
            "    return -1 " ..
            "end " ..
            " " ..
            "local status = tonumber(activity[1]) " ..
            "if status ~= 1 then " ..
            "    return -2 " ..
            "end " ..
            " " ..
            "if redis.call('SISMEMBER', userKey, userId) == 1 then " ..
            "    return -3 " ..
            "end " ..
            " " ..
            "local stock = tonumber(redis.call('GET', stockKey)) " ..
            "if stock <= 0 then " ..
            "    return 0 " ..
            "end " ..
            " " ..
            "redis.call('DECR', stockKey) " ..
            "redis.call('SADD', userKey, userId) " ..
            "return 1"
        );
        script.setResultType(Long.class);
        return script;
    }
}