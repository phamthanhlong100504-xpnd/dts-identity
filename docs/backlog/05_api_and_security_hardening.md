# 05 — Củng cố API, Security & Đồng bộ OpenAPI

- **Mức độ**: `MEDIUM`
- **File liên quan**:
  - `src/main/java/com/dts/identity/service/AuthService.java`
  - `src/main/java/com/dts/identity/service/UserService.java`
  - `src/main/java/com/dts/identity/config/SecurityConfig.java`
  - `src/main/java/com/dts/identity/config/RedisConfig.java`
  - `openapi.json`

## Các đầu việc cần làm sau
1. **Chống User Enumeration trên 3 endpoint OTP**:
   - `verifyCode`, `resetPassword`, `resendVerification` hiện ném `"User not found"` (`400`). Đổi sang thông báo lỗi chung (`"Invalid or expired verification code"`) hoặc trả `200` ẩn danh ở `resendVerification` như `forgotPassword`.
2. **Siết quyền `/actuator/metrics` và `/actuator/prometheus`**:
   - Đổi từ `.anyRequest().authenticated()` sang `.hasRole("ADMIN")` trong `SecurityConfig.java` để tránh tài khoản học viên đọc được metrics hệ thống.
3. **Hardening `RedisConfig`**:
   - Thay `LaissezFaireSubTypeValidator.instance` + `DefaultTyping.EVERYTHING` bằng `BasicPolymorphicTypeValidator` giới hạn whitelist package hoặc `Jackson2JsonRedisSerializer<>(UserResponse.class)`.
4. **Validate regex khi Admin tạo Role / Permission**:
   - Kiểm tra tên Role khớp `ROLE_[A-Z][A-Z0-9_]*` và Permission khớp `[a-z][a-z0-9_-]*:[a-z][a-z0-9_-]*` để không gây `401` hàng loạt bên `dts-content-builder` và `dts-media`.
5. **Đồng bộ `openapi.json` & chuẩn hóa DTO**:
   - Export lại `openapi.json` từ `/api-docs` để bổ sung 5 endpoint còn thiếu (`PUT /users/me/license`, `PATCH /admin/users/{id}/password`, `GET /admin/me/capabilities`, `GET /admin/operations/identity-status`, `GET /admin/analytics/users-summary`) cho `dts-system-fontend`.
   - Cân nhắc thống nhất độ dài `username` giữa DTO (`20`) và DB (`50` từ V5), thêm `@Past` cho `UpdateMyProfileRequest.birthOfDate`.
