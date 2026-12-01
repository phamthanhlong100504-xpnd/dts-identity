# 02 — Siết chặt trạng thái `PENDING` (Chưa xác minh Email)

- **Mức độ**: `HIGH`
- **File liên quan**:
  - `dts-identity`: `src/main/java/com/dts/identity/service/AuthService.java`
  - `dts-app`: `src/features/session/session-service.ts`

## Vấn đề hiện tại
1. `POST /api/v1/auth/register` tạo user `status = PENDING` nhưng cấp ngay `accessToken` + `refreshToken`.
2. `POST /api/v1/auth/login` không chặn tài khoản `PENDING`.

## Lý do chưa làm ngay (Breaking Change)
`dts-app` (`session-service.ts#L138-L145`) gọi `/api/v1/auth/register`, lấy ngay `accessToken` trả về để gọi `GET /api/v1/users/me` và đăng nhập thẳng vào ứng dụng trước khi người dùng xác minh OTP. Nếu chặn `PENDING` ở backend lúc này, luồng đăng ký Mobile App sẽ bị lỗi.

## Kế hoạch thực hiện sau
1. Phối hợp cập nhật UI/luồng đăng ký bên `dts-app` (chuyển sang màn hình nhập OTP `/auth/verify` ngay sau `/auth/register`, sau đó mới login hoặc nhận token từ `/verify`).
2. Cập nhật `AuthService.register` không cấp token (hoặc `AuthService.login` từ chối `PENDING` với mã lỗi rõ ràng để app điều hướng sang màn hình xác minh email).
