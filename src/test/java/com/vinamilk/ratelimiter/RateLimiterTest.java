package com.vinamilk.ratelimiter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

class RateLimiterTest {

    private RateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        rateLimiter = new RateLimiter();
    }

    // Test case 1: Chưa vượt limit -> cho phép.
    @Test
    void testUnderLimitAllowed() {
        rateLimiter.configure("client-A", 3, 60);

        assertTrue(rateLimiter.isAllowed("client-A")); // request 1/3
        assertTrue(rateLimiter.isAllowed("client-A")); // request 2/3
        assertTrue(rateLimiter.isAllowed("client-A")); // request 3/3
    }

    // Test case 2: Đã vượt limit -> từ chối.
    @Test
    void testOverLimitRejected() {
        rateLimiter.configure("client-A", 3, 60);

        assertTrue(rateLimiter.isAllowed("client-A")); // 1/3
        assertTrue(rateLimiter.isAllowed("client-A")); // 2/3
        assertTrue(rateLimiter.isAllowed("client-A")); // 3/3
        assertFalse(rateLimiter.isAllowed("client-A")); // Vượt limit -> false
        assertFalse(rateLimiter.isAllowed("client-A")); // Vẫn bị chặn -> false
    }

    // Test case 3: Hết window -> reset.
    @Test
    void testWindowResetAfterExpiry() throws InterruptedException {
        // Cấu hình tối đa 2 requests trong 1 giây (1000 ms)
        rateLimiter.configure("client-A", 2, 1);

        assertTrue(rateLimiter.isAllowed("client-A")); // 1/2
        assertTrue(rateLimiter.isAllowed("client-A")); // 2/2
        assertFalse(rateLimiter.isAllowed("client-A")); // Vượt limit -> false

        // Đợi 1.1 giây (1100 ms) để vượt qua thời gian window
        Thread.sleep(1100);

        // Window mới -> cho phép request tiếp
        assertTrue(rateLimiter.isAllowed("client-A")); // 1/2 ở cửa sổ mới
    }

    // Test case mở rộng: Đảm bảo hoạt động đúng trong môi trường đa luồng (Thread-Safety)
    @Test
    void testConcurrencyThreadSafety() throws Exception {
        int maxRequests = 100;
        int totalThreads = 10;
        int requestsPerThread = 15; // Tổng cộng 150 requests (vượt quá giới hạn 100)
        
        rateLimiter.configure("client-concurrent", maxRequests, 10);

        ExecutorService executor = Executors.newFixedThreadPool(totalThreads);
        CountDownLatch latch = new CountDownLatch(1);
        
        List<Future<Boolean>> futures = new ArrayList<>();

        for (int i = 0; i < totalThreads * requestsPerThread; i++) {
            futures.add(executor.submit(() -> {
                try {
                    // Đợi latch mở để các thread cùng bắn request đồng thời
                    latch.await();
                    return rateLimiter.isAllowed("client-concurrent");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }));
        }

        // Kích hoạt tất cả thread chạy cùng lúc
        latch.countDown();
        
        int allowedCount = 0;
        int rejectedCount = 0;

        for (Future<Boolean> future : futures) {
            if (future.get()) {
                allowedCount++;
            } else {
                rejectedCount++;
            }
        }

        executor.shutdown();

        // Kiểm tra xem số lượng request được phép có đúng bằng giới hạn tối đa (100) hay không
        assertEquals(maxRequests, allowedCount, "Số request được chấp nhận phải đúng bằng maxRequests");
        assertEquals(50, rejectedCount, "Số request bị chặn phải là 50");
    }
}
