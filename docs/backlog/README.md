# Backlog Cải thiện & Tối ưu — `dts-identity`

Thư mục này lưu các hạng mục kỹ thuật đã được phát hiện trong quá trình kiểm toán hệ thống nhưng **cố ý hoãn lại** vì cần phối hợp trên VPS, động chạm tới nhiều microservice khác hoặc cần thay đổi luồng phía Frontend/Mobile App.

| # | Hạng mục | Mức độ | Lý do tạm hoãn | Chi tiết |
|---|---|---|---|---|
| 01 | `.env` VPS, gỡ secret khỏi `docker-compose.prod.yml` & xoay `JWT_ACCESS_SECRET` | **CRITICAL** | Cần kiểm tra/tạo `/dts/identity-service/.env` trên VPS trước (do `deploy.yml` không copy `.env`), và xoay JWT secret cần đồng bộ 7 backend + Gateway | [01_vps_env_and_secrets_rotation.md](01_vps_env_and_secrets_rotation.md) |
| 02 | Chặn tài khoản `PENDING` (chưa verify email) đăng nhập | **HIGH** | `dts-app` hiện gọi `/auth/register` rồi dùng ngay `accessToken` để vào app trước khi verify OTP | [02_pending_user_verification_enforcement.md](02_pending_user_verification_enforcement.md) |
| 03 | Thu hồi Access JWT tức thì qua Redis Blacklist | **HIGH** | Cần thống nhất cơ chế kiểm tra tập trung nếu muốn có hiệu lực ngay ở 6 service khác | [03_access_token_redis_blacklist.md](03_access_token_redis_blacklist.md) |
| 04 | Database Hardening (`V18` migration, dọn token/OTP, `ddl-auto: validate`, N+1) | **MEDIUM** | Cần test đầy đủ trên PostgreSQL/Flyway trước khi áp dụng migration mới | [04_database_hardening_v18.md](04_database_hardening_v18.md) |
| 05 | API & Security Hardening (User enumeration OTP, Actuator, Redis typing, OpenAPI) | **MEDIUM** | Cần rà soát tương thích FE (`dts-system-fontend`) và test chi tiết | [05_api_and_security_hardening.md](05_api_and_security_hardening.md) |
