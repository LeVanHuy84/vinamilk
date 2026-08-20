# Vinamilk Graduate Talent Program 2026 - Rate Limiter Assignment

Dự án này triển khai một bộ giới hạn tần suất request (**Rate Limiter**) thuần in-memory bằng ngôn ngữ **Java 25**, sử dụng thuật toán **Sliding Window Log** (Cửa sổ trượt) đảm bảo tính chính xác và an toàn đa luồng (**Thread-safe**).

---

## 1. Cấu Trúc Thư Mục Dự Án

```text
vinamilk/
├── docs/
│   ├── vinamilk_rate_limiter_assignment.md  # Yêu cầu đề bài
│   └── rate_limiter_design.md               # Phân tích thuật toán & thiết kế
├── src/
│   ├── main/java/com/vinamilk/ratelimiter/
│   │   └── RateLimiter.java                 # Mã nguồn thuật toán chính
│   └── test/java/com/vinamilk/ratelimiter/
│       └── RateLimiterTest.java             # Bộ test cases (JUnit 5)
├── build.gradle                             # Cấu hình dự án (Java 25 + JUnit 5)
├── settings.gradle                          # Tên dự án Gradle
├── .gitignore                               # Bỏ qua các file sinh ra tự động
└── README.md                                # Hướng dẫn chạy và giải trình
```

---

## 2. Hướng Dẫn Chạy Dự Án & Test Cases

Dự án được cấu hình bằng Gradle tương thích hoàn toàn với **Java 25**. Cách chạy thuận tiện nhất là thông qua IDE (VS Code hoặc IntelliJ IDEA).

### Cách 1: Chạy trực tiếp trên VS Code (Khuyên dùng)
1. Mở thư mục `vinamilk` bằng VS Code.
2. Cài đặt plugin **Extension Pack for Java** (của Red Hat/Microsoft).
3. Mở file [RateLimiterTest.java](file:///d:/VsCode/Java/vinamilk/src/test/java/com/vinamilk/ratelimiter/RateLimiterTest.java).
4. Nhấp vào nút **Run Test** (icon hình tam giác màu xanh) hiển thị phía trên tên class hoặc bên cạnh từng hàm test để chạy thử.

### Cách 2: Chạy thông qua Gradle CLI (Nếu máy đã cài sẵn Gradle)
Chạy lệnh sau tại thư mục gốc của dự án:
```bash
gradle test
```

---

## 3. Các Test Cases Đã Triển Khai

Trong [RateLimiterTest.java](file:///d:/VsCode/Java/vinamilk/src/test/java/com/vinamilk/ratelimiter/RateLimiterTest.java) có 4 bài test quan trọng:
1. **`testUnderLimitAllowed`**: Xác minh các request hợp lệ nằm dưới giới hạn luôn được chấp thuận.
2. **`testOverLimitRejected`**: Xác minh các request vượt quá giới hạn cấu hình sẽ bị từ chối chính xác.
3. **`testWindowResetAfterExpiry`**: Xác minh hệ thống tự động trượt cửa sổ thời gian và khôi phục (reset) quyền request sau khi hết chu kỳ giới hạn.
4. **`testConcurrencyThreadSafety`**: Giả lập môi trường chạy đa luồng cực kỳ khắc nghiệt (10 Thread bắn 150 request đồng thời). Test case này đảm bảo không xảy ra hiện tượng Race Condition và kiểm soát số lượng request được phép chuẩn xác 100%.

---

## 4. Giải Trình Thiết Kế & Khả Năng Scale (Tóm Tắt)

* **Thuật toán sử dụng:** **Sliding Window Log**. Giúp loại bỏ hoàn toàn vấn đề *Bursting* (quá tải ở biên thời gian giữa hai cửa sổ) so với thuật toán *Fixed Window*.
* **An toàn đa luồng (Thread-safety):** 
  * Sử dụng `ConcurrentHashMap` để lưu trữ dữ liệu các client.
  * Đồng bộ hóa (synchronized) dựa trên chính Queue lưu trữ timestamp của từng client cụ thể. Nhờ đó, việc khoá luồng (lock) chỉ ảnh hưởng ở mức độ cá nhân từng client, không làm giảm hiệu năng hệ thống tổng thể (Global Lock).
* **Định hướng mở rộng trong tương lai:**
  * **Chuyển sang Distributed:** Thay thế `ConcurrentHashMap` bằng **Redis** (dùng cấu trúc dữ liệu `Sorted Set` và script Lua) để chia sẻ bộ nhớ khi scale ứng dụng lên nhiều container độc lập.
  * **Memory Cleanup:** Triển khai một Worker Thread định kỳ dọn dẹp các client không còn hoạt động để tránh hiện tượng rò rỉ bộ nhớ (Memory Leak) khi chạy in-memory trong thời gian dài.
