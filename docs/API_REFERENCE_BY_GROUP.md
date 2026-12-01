# Danh mục API `dts-identity` — Phân chia theo 8 Nhóm Chức năng

> Tài liệu này tổng hợp và phân nhóm toàn bộ **37 API endpoints** thực tế đang hoạt động trong `src/main/java/com/dts/identity/controller/`, giúp tra cứu nhanh theo nghiệp vụ.

---

## Mục lục Nhanh

| # | Nhóm API | Base Path | Số lượng | Đối tượng sử dụng |
|---|---|---|---|---|
| 1 | [Đăng nhập, Đăng ký & Phiên làm việc](#nhóm-1-đăng-nhập-đăng-ký--phiên-làm-việc-4-apis) | `/api/v1/auth` | 4 | Client / App / Web |
| 2 | [Xác minh OTP & Quản lý Mật khẩu](#nhóm-2-xác-minh-otp--quản-lý-mật-khẩu-5-apis) | `/api/v1/auth` | 5 | Client / App / Web |
| 3 | [Kiểm tra Token nội bộ / Gateway](#nhóm-3-kiểm-tra-token-nội-bộ--gateway-1-api) | `/api/v1/auth` | 1 | API Gateway / Service |
| 4 | [Hồ sơ Cá nhân Học viên](#nhóm-4-hồ-sơ-cá-nhân-học-viên-4-apis) | `/api/v1/users` | 4 | Người dùng đã đăng nhập |
| 5 | [Quản trị Người dùng (Admin)](#nhóm-5-quản-trị-người-dùng-admin-7-apis) | `/api/v1/admin/users` | 7 | `ROLE_ADMIN` |
| 6 | [Quản trị Vai trò & Phân quyền (Admin RBAC)](#nhóm-6-quản-trị-vai-trò--phân-quyền-admin-rbac-12-apis) | `/api/v1/admin` | 12 | `ROLE_ADMIN` |
| 7 | [Năng lực UI, Giám sát & Thống kê Admin](#nhóm-7-năng-lực-ui-giám-sát--thống-kê-admin-3-apis) | `/api/v1/admin` | 3 | User / `ROLE_ADMIN` + Permission |
| 8 | [Hệ thống (Health Check)](#nhóm-8-hệ-thống-1-api) | `/` | 1 | Public / Monitoring |

### Quy ước chung
- **Port mặc định**: `8081` (qua `dts-gateway` `:8888` với prefix `/api/identity/**` hoặc `/api/v1/auth/**`, `/api/v1/users/**`).
- **Rate Limit (theo IP)**: `10 request/phút` cho nhóm `/api/v1/auth/**`; `30 request/phút` cho các API còn lại (vượt quá trả `429 RATE-429`).
- **Response chuẩn `ApiResponse<T>`**:
  ```json
  {
    "success": true,
    "message": "Success",
    "data": { ... },
    "errorCode": null,
    "traceId": null,
    "timestamp": "2026-11-30T04:00:00Z"
  }
  ```
  *(Trừ `GET /`, `GET /api/v1/admin/operations/identity-status`, `GET /api/v1/admin/analytics/users-summary` trả JSON object trực tiếp không bọc `ApiResponse`).*

---

## Nhóm 1: Đăng nhập, Đăng ký & Phiên làm việc (4 APIs)

| Method | Endpoint | Auth | Status | Mô tả |
|---|---|---|---|---|
| `POST` | `/api/v1/auth/register` | Public | `201` | Đăng ký tài khoản học viên (`ROLE_STUDENT`, trạng thái `PENDING`), gửi OTP email và trả cặp token |
| `POST` | `/api/v1/auth/login` | Public | `200` | Đăng nhập bằng `username` hoặc `email` + `password`; khóa tạm 30 phút nếu sai 5 lần |
| `POST` | `/api/v1/auth/refresh` | Public | `200` | Đổi Refresh Token lấy cặp Access + Refresh Token mới (rotate token cũ) |
| `POST` | `/api/v1/auth/logout` | **Bearer** | `200` | Thu hồi toàn bộ Refresh Token của tài khoản hiện tại |

### Chi tiết Input / Output Nhóm 1

#### 1.1. `POST /api/v1/auth/register`
- **Request (`RegisterRequest`)**:
  ```json
  {
    "username": "testuser",       // bắt buộc, 3–20 ký tự
    "email": "test@example.com",  // bắt buộc, đúng định dạng email
    "password": "Test@1234",      // bắt buộc, 8–100 ký tự
    "fullName": "Test User",      // bắt buộc, tối đa 100 ký tự
    "birthOfDate": "2000-01-01",  // bắt buộc, yyyy-MM-dd, ngày quá khứ
    "phoneNumber": "0123456789"   // bắt buộc, tối đa 20 ký tự
  }
  ```
- **Response `data` (`AuthResponse`)**:
  ```json
  {
    "accessToken": "<jwt>",
    "refreshToken": "<jwt>",
    "tokenType": "Bearer",
    "expiresIn": 900,
    "user": {
      "id": "uuid",
      "username": "testuser",
      "email": "test@example.com",
      "fullName": "Test User",
      "roles": ["ROLE_STUDENT"],
      "permissions": ["questions:read", "exams:read", "..."],
      "selectedLicenseClass": null
    }
  }
  ```

#### 1.2. `POST /api/v1/auth/login`
- **Request (`LoginRequest`)**:
  ```json
  {
    "username": "testuser",   // bắt buộc (nhận username hoặc email)
    "password": "Test@1234",  // bắt buộc
    "deviceInfo": "Web Chrome" // tùy chọn
  }
  ```
- **Response `data`**: `AuthResponse` (như trên).

#### 1.3. `POST /api/v1/auth/refresh`
- **Request (`RefreshTokenRequest`)**: `{ "refreshToken": "<jwt>" }`
- **Response `data`**: `AuthResponse` (cấp cặp token mới, đọc lại `roles` & `permissions` mới nhất từ DB).

#### 1.4. `POST /api/v1/auth/logout`
- **Header**: `Authorization: Bearer <accessToken>`
- **Response**: `ApiResponse<Void>` (`message: "Logged out"`).

---

## Nhóm 2: Xác minh OTP & Quản lý Mật khẩu (5 APIs)

| Method | Endpoint | Auth | Status | Mô tả |
|---|---|---|---|---|
| `POST` | `/api/v1/auth/verify` | Public | `200` | Xác thực OTP (`REGISTER`, `RESET_PASSWORD`, `CHANGE_EMAIL`); nếu `REGISTER` chuyển user sang `ACTIVE` |
| `POST` | `/api/v1/auth/resend-verification` | Public | `200` | Vô hiệu hóa OTP cũ cùng loại và gửi lại OTP mới qua email |
| `POST` | `/api/v1/auth/change-password` | **Bearer** | `200` | Đổi mật khẩu khi đang đăng nhập, thu hồi toàn bộ Refresh Token |
| `POST` | `/api/v1/auth/forgot-password` | Public | `200` | Yêu cầu OTP đặt lại mật khẩu (luôn trả `200` để tránh dò tài khoản) |
| `POST` | `/api/v1/auth/reset-password` | Public | `200` | Xác thực OTP `RESET_PASSWORD` và đặt mật khẩu mới, mở khóa brute-force, thu hồi token |

### Chi tiết Input Nhóm 2
- **`POST /api/v1/auth/verify`** (`VerifyCodeRequest`): `{ "identifier": "username|email", "code": "123456", "type": "REGISTER" }`
- **`POST /api/v1/auth/resend-verification`** (`ResendVerificationRequest`): `{ "identifier": "username|email", "type": "REGISTER" }`
- **`POST /api/v1/auth/change-password`** (`ChangePasswordRequest`): `{ "oldPassword": "...", "newPassword": "..." }` (`newPassword` 8–100 ký tự)
- **`POST /api/v1/auth/forgot-password`** (`ForgotPasswordRequest`): `{ "identifier": "username|email" }`
- **`POST /api/v1/auth/reset-password`** (`ResetPasswordRequest`): `{ "identifier": "username|email", "code": "123456", "newPassword": "..." }`
  *(Lưu ý: không gọi `/verify` với `type = RESET_PASSWORD` trước `/reset-password` vì `/verify` sẽ đánh dấu OTP đã dùng).*

---

## Nhóm 3: Kiểm tra Token nội bộ / Gateway (1 API)

| Method | Endpoint | Auth | Status | Mô tả |
|---|---|---|---|---|
| `GET` | `/api/v1/auth/validate` | Public (đọc Header `Authorization`) | `200` | Giải mã & xác thực Access JWT, trả về danh tính và quyền cho Gateway/Service khác |

- **Response `data` (`TokenValidationResponse`)**:
  ```json
  {
    "valid": true,
    "userId": "uuid",
    "username": "testuser",
    "roles": ["ROLE_STUDENT"],
    "permissions": ["questions:read", "exams:read"]
  }
  ```

---

## Nhóm 4: Hồ sơ Cá nhân Học viên (4 APIs)

Tất cả yêu cầu `Authorization: Bearer <accessToken>`. Chủ thể luôn lấy từ JWT (`userId`).

| Method | Endpoint | Auth | Status | Mô tả |
|---|---|---|---|---|
| `GET` | `/api/v1/users/me` | **Bearer** | `200` | Xem hồ sơ cá nhân (đọc từ Redis cache `users::{id}` TTL 30 phút hoặc DB) |
| `PUT` | `/api/v1/users/me` | **Bearer** | `200` | Cập nhật `username`, `email`, `fullName`, `birthOfDate`, `phoneNumber`; đổi email sẽ xóa `emailVerifiedAt` |
| `PUT` | `/api/v1/users/me/license` | **Bearer** | `200` | Chọn hạng GPLX (`A1`, `A`, `B1`, `B`, `C1`, `C`, `D1`, `D2`, `D`, `BE`, `C1E`, `CE`, `D1E`, `D2E`, `DE`) |
| `GET` | `/api/v1/users/me/roles` | **Bearer** | `200` | Xem danh sách `Role` và `Permission` hiện có của bản thân trong DB |

### Chi tiết Input / Output Nhóm 4
- **`PUT /api/v1/users/me`** (`UpdateMyProfileRequest`): các field đều optional, nhưng nếu truyền không được chỉ toàn khoảng trắng (`.*\\S.*`). Trả về `UserResponse`.
- **`PUT /api/v1/users/me/license`** (`UpdateLicenseRequest`): `{ "licenseClass": "B" }` → trả `data`: `{ "licenseClass": "B" }`.
- **`GET /api/v1/users/me/roles`**: trả `List<RoleResponse>` (`[{ "id": "uuid", "name": "ROLE_STUDENT", "permissions": [...] }]`).

---

## Nhóm 5: Quản trị Người dùng — Admin (7 APIs)

Toàn bộ nhóm yêu cầu `Authorization: Bearer <accessToken>` với **`ROLE_ADMIN`**.

| Method | Endpoint | Query / Body | Status | Mô tả |
|---|---|---|---|---|
| `GET` | `/api/v1/admin/users` | `?page=0&size=20&search=&status=&role=` | `200` | Danh sách phân trang user active, hỗ trợ tìm theo keyword & lọc `status` / `role` |
| `GET` | `/api/v1/admin/users/{id}` | Path `UUID id` | `200` | Xem chi tiết 1 user (`UserResponse`) |
| `POST` | `/api/v1/admin/users` | `CreateUserRequest` (`roleIds` tùy chọn) | `201` | Admin tạo user (`ACTIVE` + `emailVerifiedAt` ngay, không cần OTP) |
| `PUT` | `/api/v1/admin/users/{id}` | `UpdateUserRequest` (gồm cả `status`) | `200` | Cập nhật thông tin & trạng thái user, phát `USER_UPDATED` |
| `PATCH` | `/api/v1/admin/users/{id}/status` | `UpdateUserStatusRequest` (`status`) | `200` | Đổi trạng thái; nếu `BANNED`/`LOCKED` sẽ thu hồi refresh token; nếu `ACTIVE` xóa khóa tạm |
| `PATCH` | `/api/v1/admin/users/{id}/password` | `AdminResetPasswordRequest` (`password`) | `200` | Đặt lại mật khẩu, xóa đếm sai & thu hồi mọi refresh token |
| `DELETE` | `/api/v1/admin/users/{id}` | Path `UUID id` | `200` | Xóa mềm user (`deleted_at = now`), thu hồi token, phát `USER_DELETED` |

---

## Nhóm 6: Quản trị Vai trò & Phân quyền — Admin RBAC (12 APIs)

Toàn bộ nhóm yêu cầu `Authorization: Bearer <accessToken>` với **`ROLE_ADMIN`**.

### 6.1. Gán & Thu hồi Role cho User (3 APIs)
| Method | Endpoint | Input | Status | Mô tả |
|---|---|---|---|---|
| `GET` | `/api/v1/admin/users/{id}/roles` | Path `UUID id` | `200` | Lấy danh sách role & permission của 1 user |
| `POST` | `/api/v1/admin/roles/assign` | `{ "userId": "uuid", "roleId": "uuid" }` | `201` | Gán thêm role cho user |
| `DELETE` | `/api/v1/admin/users/{userId}/roles/{roleId}` | Path `userId`, `roleId` | `200` | Thu hồi role khỏi user |

### 6.2. Quản lý Danh mục Role (3 APIs)
| Method | Endpoint | Input | Status | Mô tả |
|---|---|---|---|---|
| `GET` | `/api/v1/admin/roles` | — | `200` | Liệt kê tất cả role active cùng danh sách permission của mỗi role |
| `POST` | `/api/v1/admin/roles` | `{ "name": "ROLE_TEACHER" }` (3–50 ký tự) | `201` | Tạo role mới (tự động uppercase + thêm prefix `ROLE_`) |
| `DELETE` | `/api/v1/admin/roles/{id}` | Path `UUID id` | `200` | Xóa mềm role (vẫn giữ lịch sử liên kết) |

### 6.3. Quản lý Danh mục Permission & Gán vào Role (6 APIs)
| Method | Endpoint | Input | Status | Mô tả |
|---|---|---|---|---|
| `GET` | `/api/v1/admin/permissions` | — | `200` | Liệt kê tất cả permission active (`id`, `name`, `displayName`, `resource`) |
| `POST` | `/api/v1/admin/permissions` | `{ "name", "displayName", "resource" }` | `201` | Tạo permission mới |
| `PUT` | `/api/v1/admin/permissions/{id}` | `{ "name?", "displayName?", "resource?" }` | `200` | Cập nhật thông tin permission |
| `DELETE` | `/api/v1/admin/permissions/{id}` | Path `UUID id` | `200` | Xóa mềm permission & xóa các liên kết trong `role_permissions` |
| `POST` | `/api/v1/admin/roles/{roleId}/permissions/{permissionId}` | Path `roleId`, `permissionId` | `201` | Gán permission vào role |
| `DELETE` | `/api/v1/admin/roles/{roleId}/permissions/{permissionId}` | Path `roleId`, `permissionId` | `200` | Gỡ permission khỏi role |

---

## Nhóm 7: Năng lực UI, Giám sát & Thống kê Admin (3 APIs)

| Method | Endpoint | Auth / Permission | Status | Mô tả |
|---|---|---|---|---|
| `GET` | `/api/v1/admin/me/capabilities` | **Bearer** (mọi user `ACTIVE`) | `200` | Trả `ApiResponse<Grant>` gồm `canEnterAdmin`, `pages` (25 màn hình), `resources` (30 tài nguyên) dựa trên **giao giữa quyền DB và JWT claims** |
| `GET` | `/api/v1/admin/operations/identity-status` | `ROLE_ADMIN` + `PERM_system-status:read` | `200` | Kiểm tra khả năng đọc PostgreSQL (`SELECT 1`), trả JSON trực tiếp kèm `Cache-Control: no-store` |
| `GET` | `/api/v1/admin/analytics/users-summary` | `ROLE_ADMIN` + `PERM_reports:read` | `200` | Thống kê user theo `status`, `role` và `uniqueSignedInAccounts` trong khoảng `?from=&to=` (tối đa 366 ngày) |

---

## Nhóm 8: Hệ thống (1 API)

| Method | Endpoint | Auth | Status | Mô tả |
|---|---|---|---|---|
| `GET` | `/` | Public | `200` | Health check cơ bản trả `{ "service": "identity-service", "status": "UP", "timestamp": "..." }` |

*(Ngoài ra Spring Boot Actuator còn mở `/actuator/health`, `/actuator/info` public và `/actuator/metrics`, `/actuator/prometheus`; Swagger UI tại `/swagger-ui.html` và OpenAPI động tại `/api-docs`).*
