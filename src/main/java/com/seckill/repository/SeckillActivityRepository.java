package com.seckill.repository;

import com.seckill.entity.SeckillActivity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface SeckillActivityRepository extends JpaRepository<SeckillActivity, Long> {

    @Modifying
    @Query("UPDATE SeckillActivity SET stockCount = stockCount - 1 WHERE id = :id AND stockCount > 0")
    int decreaseStock(@Param("id") Long id);

    @Query("SELECT sa FROM SeckillActivity sa WHERE sa.id = :id AND sa.startTime <= :now AND sa.endTime >= :now AND sa.status = 1")
    SeckillActivity findActiveActivity(@Param("id") Long id, @Param("now") LocalDateTime now);
}