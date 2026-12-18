package com.example.smart_learning;

import com.example.smart_learning.common.error.BusinessException;
import com.example.smart_learning.common.error.ErrorCode;
import com.example.smart_learning.config.WorkerPools;
import com.example.smart_learning.course.dto.CourseRequest;
import com.example.smart_learning.course.service.CourseAdminService;
import com.example.smart_learning.security.UserDetailsServiceImpl;
import com.example.smart_learning.seckill.entity.SeckillActivity;
import com.example.smart_learning.seckill.service.SeckillStockService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 只在独立的测试数据库和 Redis 上启用，避免影响演示数据。 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "SL_ISOLATED_TESTS", matches = "true")
class PersistenceRegressionTest {

    @Autowired private CourseAdminService courses;
    @Autowired private UserDetailsServiceImpl users;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private SeckillStockService stocks;

    @Test
    void invalidTeacherRollsBackSavedCourse() {
        var admin = users.loadUserByUsername("admin");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(admin, null, admin.getAuthorities()));
        String title = "rollback-" + UUID.randomUUID();
        try {
            var request = new CourseRequest(title, null, "Java", "基础", null, null,
                    BigDecimal.ONE, null, "DRAFT", List.of(Long.MAX_VALUE));
            BusinessException error = assertThrows(BusinessException.class, () -> courses.create(request));
            assertEquals(ErrorCode.NOT_FOUND.code(), error.getCode());
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM course WHERE title = ?", Integer.class, title));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void oneSeatCannotBeClaimedTwiceOrRestoredTwice() throws Exception {
        var activity = new SeckillActivity();
        long id = ThreadLocalRandom.current().nextLong(Long.MIN_VALUE, -1L);
        activity.setId(id);
        activity.setAvailableStock(1);
        var now = LocalDateTime.now(ZoneOffset.UTC);
        activity.setStartAt(now.minusMinutes(2));
        activity.setEndAt(now.plusMinutes(2));
        long time = now.toInstant(ZoneOffset.UTC).toEpochMilli();
        var pool = WorkerPools.bounded("stock-test-", 2, 2);
        var start = new CountDownLatch(1);
        try {
            assertTrue(stocks.ensureStock(activity));
            var first = pool.submit(() -> {
                start.await();
                return stocks.claim(activity, 101L, time);
            });
            var second = pool.submit(() -> {
                start.await();
                return stocks.claim(activity, 102L, time);
            });
            start.countDown();
            long a = first.get(5, TimeUnit.SECONDS);
            long b = second.get(5, TimeUnit.SECONDS);
            assertEquals(List.of(SeckillStockService.SOLD_OUT, 0L), List.of(a, b).stream().sorted().toList());
            assertTrue(stocks.ensureStock(activity));
            assertEquals(0, stocks.remaining(id));
            long winner = a == 0 ? 101L : 102L;
            stocks.restoreAll(id, winner);
            stocks.restoreAll(id, winner);
            assertEquals(1, stocks.remaining(id));
        } finally {
            pool.shutdownNow();
            stocks.clear(id);
        }
    }
}
