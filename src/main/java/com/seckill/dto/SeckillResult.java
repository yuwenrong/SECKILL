package com.seckill.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SeckillResult<T> {
    private Integer code;
    private String message;
    private T data;

    public static <T> SeckillResult<T> success(T data) {
        return new SeckillResult<>(200, "success", data);
    }

    public static <T> SeckillResult<T> success() {
        return new SeckillResult<>(200, "success", null);
    }

    public static <T> SeckillResult<T> error(String message) {
        return new SeckillResult<>(500, message, null);
    }

    public static <T> SeckillResult<T> error(Integer code, String message) {
        return new SeckillResult<>(code, message, null);
    }
}