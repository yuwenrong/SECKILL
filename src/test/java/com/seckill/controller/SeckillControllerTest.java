package com.seckill.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.seckill.dto.SeckillRequest;
import com.seckill.service.SeckillService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SeckillController.class)
class SeckillControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private SeckillService seckillService;

    @Test
    void testSeckill_Success() throws Exception {
        // given
        SeckillRequest request = new SeckillRequest();
        request.setActivityId(1L);
        request.setUserId(1001L);

        when(seckillService.seckill(eq(1L), eq(1001L)))
            .thenReturn("抢购成功！订单处理中...");

        // when & then
        mockMvc.perform(post("/api/seckill/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.message").value("success"))
            .andExpect(jsonPath("$.data").value("抢购成功！订单处理中..."));
    }

    @Test
    void testSeckill_Failure() throws Exception {
        // given
        SeckillRequest request = new SeckillRequest();
        request.setActivityId(1L);
        request.setUserId(1001L);

        when(seckillService.seckill(eq(1L), eq(1001L)))
            .thenReturn("商品已抢光");

        // when & then
        mockMvc.perform(post("/api/seckill/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(500))
            .andExpect(jsonPath("$.message").value("商品已抢光"));
    }

    @Test
    void testSeckill_ValidationFailed() throws Exception {
        // given - 缺少必要参数
        SeckillRequest request = new SeckillRequest();
        // activityId 和 userId 都为空

        // when & then
        mockMvc.perform(post("/api/seckill/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void testInitStock() throws Exception {
        // given
        when(seckillService.initStock(1L)).thenReturn(null);

        // when & then
        mockMvc.perform(post("/api/seckill/init/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void testUpdateActivityStatus() throws Exception {
        // given
        when(seckillService.updateActivityStatus(1L, 2)).thenReturn(null);

        // when & then
        mockMvc.perform(post("/api/seckill/activity/status")
                .param("activityId", "1")
                .param("status", "2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }
}