# 03 — Thu hồi Access JWT tức thì qua Redis Blacklist

- **Mức độ**: `HIGH`
- **File liên quan**:
  - `src/main/java/com/dts/identity/service/AuthService.java`
  - `src/main/java/com/dts/identity/service/UserService.java`
  - `src/main/java/com/dts/identity/security/JwtAuthenticationFilter.java`

## Vấn đề hiện tại
Khi người dùng gọi `/auth/logout`, đổi/reset mật khẩu, hoặc bị Admin khóa (`BANNED` / `LOCKED`) / xóa mềm (`deleteUser`), hệ thống mới thu hồi `refresh_tokens` trong DB. Access JWT đã cấp vẫn còn hiệu lực tối đa **15 phút** (`900000ms`).

## Phương án thực hiện sau
1. Tạo `TokenBlacklistService` sử dụng `StringRedisTemplate` (có `try/catch` fallback an toàn nếu Redis gián đoạn):
   - Khi logout / changePassword / resetPassword / ban / lock / deleteUser, lưu `auth:revoked-after:{userId}` = `Instant.now().getEpochSecond()` với TTL = `jwt.access-token.expiration-ms`.
   - Trong `JwtAuthenticationFilter` và `AuthService.validateToken`, từ chối token nếu `claims.getIssuedAt().toInstant().getEpochSecond() < revokedAfter`.
2. **Lưu ý liên dịch vụ**: Cơ chế này chặn tức thì mọi request đi vào `dts-identity` (`/users/me`, `/admin/**`, `/auth/validate`). Để chặn tức thì ở 6 service còn lại (`dts-practice`, `dts-examination`...), cần bật và kiểm tra tập trung tại `dts-gateway` hoặc cho các service chia sẻ cùng Redis blacklist.
