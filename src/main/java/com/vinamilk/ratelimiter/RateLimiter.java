package com.vinamilk.ratelimiter;

import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class RateLimiter {

    // Lớp chứa cấu hình giới hạn cho mỗi Client
    private static class RateLimitConfig {
        final int maxRequests;
        final long windowMs;

        RateLimitConfig(int maxRequests, long windowSeconds) {
            this.maxRequests = maxRequests;
            this.windowMs = windowSeconds * 1000L;
        }
    }

    // Lưu trữ cấu hình của từng clientId
    private final ConcurrentHashMap<String, RateLimitConfig> configs = new ConcurrentHashMap<>();

    // Lưu trữ lịch sử timestamp của các request thành công cho từng clientId
    // Sử dụng ConcurrentLinkedQueue để đảm bảo Thread-safety khi thêm/xóa phần tử đồng thời
    private final ConcurrentHashMap<String, Queue<Long>> requestLogs = new ConcurrentHashMap<>();

    /**
     * Cấu hình giới hạn cho một Client.
     *
     * @param clientId      ID định danh của client.
     * @param maxRequests   Số lượng request tối đa được phép.
     * @param windowSeconds Cửa sổ thời gian tính bằng giây.
     */
    public void configure(String clientId, int maxRequests, int windowSeconds) {
        if (clientId == null || clientId.trim().isEmpty()) {
            throw new IllegalArgumentException("ClientId cannot be null or empty");
        }
        if (maxRequests <= 0 || windowSeconds <= 0) {
            throw new IllegalArgumentException("maxRequests and windowSeconds must be greater than 0");
        }
        
        configs.put(clientId, new RateLimitConfig(maxRequests, windowSeconds));
        // Reset/Khởi tạo mới hàng đợi request cho client này
        requestLogs.put(clientId, new ConcurrentLinkedQueue<>());
    }

    /**
     * Kiểm tra xem client có được phép thực hiện request tiếp theo hay không.
     *
     * @param clientId ID định danh của client.
     * @return true nếu được phép, false nếu bị chặn.
     */
    public boolean isAllowed(String clientId) {
        if (clientId == null || clientId.trim().isEmpty()) {
            return false;
        }

        RateLimitConfig config = configs.get(clientId);
        // Nếu chưa được cấu hình, mặc định cho phép
        if (config == null) {
            return true;
        }

        Queue<Long> timestamps = requestLogs.get(clientId);
        if (timestamps == null) {
            return true;
        }

        long now = System.currentTimeMillis();
        long windowStart = now - config.windowMs;

        // Đồng bộ hóa trên queue của chính client đó để đảm bảo tính nguyên tử (Atomicity)
        // khi kiểm tra kích thước và thực hiện trượt cửa sổ thời gian (Sliding Window Log)
        synchronized (timestamps) {
            // Loại bỏ các request đã nằm ngoài cửa sổ thời gian hiện tại từ đầu hàng đợi
            while (!timestamps.isEmpty() && timestamps.peek() <= windowStart) {
                timestamps.poll();
            }

            // Kiểm tra giới hạn request
            if (timestamps.size() < config.maxRequests) {
                timestamps.offer(now);
                return true;
            }

            return false;
        }
    }
}
