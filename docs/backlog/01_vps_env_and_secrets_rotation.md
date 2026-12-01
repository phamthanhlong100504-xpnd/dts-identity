# 01 — Thiết lập `.env` trên VPS, Gỡ Secret khỏi Git & Xoay Credentials

- **Mức độ**: `CRITICAL`
- **File liên quan**:
  - `docker-compose.prod.yml`
  - `docker-compose.yml`
  - `.github/workflows/deploy.yml`
  - `dts-gateway/src/main/resources/application.yaml`

## Trạng thái hiện tại
- [x] Đã tạo `/dts/identity-service/.env` (`chmod 600`) trên VPS `103.20.96.85` chứa `DB_PASSWORD`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `APP_MAIL_FROM`, `JWT_ACCESS_SECRET`, `JWT_REFRESH_SECRET`, `EUREKA_ENABLED=false`.
- [x] Đã gỡ toàn bộ mật khẩu và fallback secret viết cứng khỏi `docker-compose.prod.yml` và thêm `EUREKA_ENABLED=${EUREKA_ENABLED:-false}`.
- [ ] *(Làm sau khi cần)* Đổi mật khẩu DB/Mail/root VPS mới và xoay `JWT_ACCESS_SECRET` đồng bộ cả cụm.

## Lưu ý khi xoay mật khẩu & `JWT_ACCESS_SECRET` sau này
1. **Đổi mật khẩu DB (`postgres`)**: Container `dts-postgres` trên VPS đang dùng chung cho nhiều DB (`content-builder`, `dts_identity`, `dts_learning_intelligence`, `dts_practice`, `dts_progress`, `dts_result_db`, `examination`, `media`). Nếu đổi password user `postgres` thì phải cập nhật đồng bộ cho tất cả service dùng `dts-postgres`, hoặc tách user PostgreSQL riêng cho từng DB.
2. **Đổi Gmail App Password**: Tạo App Password mới trong Google Account và cập nhật `SPRING_MAIL_PASSWORD` trong `/dts/identity-service/.env`, sau đó `docker compose up -d`.
3. **Gỡ fallback JWT secret ở `docker-compose.yml` (local) và `dts-gateway/application.yaml`** khi chuẩn hóa toàn bộ cụm.
4. **Khi xoay `JWT_ACCESS_SECRET` mới**:
   - Sinh chuỗi **Base64 có độ dài giải mã >= 32 bytes** (bắt buộc vì `dts-progress`, `dts-result`, `dts-content-builder` chỉ decode bằng `Decoders.BASE64.decode(...)`).
   - Đồng bộ cùng lúc cho: `dts-identity`, `dts-gateway` (đồng thời sửa `JwtUtil.java` của Gateway dùng Base64 decode thay vì `UTF-8`), `dts-examination`, `dts-practice`, `dts-progress`, `dts-result`, `dts-content-builder`, `dts-media`.
   - Restart toàn bộ cụm service.
