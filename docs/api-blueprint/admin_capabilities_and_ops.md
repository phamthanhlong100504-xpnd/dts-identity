# API Blueprint: Admin Capabilities, Operations & Users Summary (`V15–V17`)

Tài liệu hóa 3 endpoint Admin bổ sung trong source code hiện tại ngoài nhóm CRUD cơ bản ở [admin.md](admin.md).

---

## 1. `GET /api/v1/admin/me/capabilities`

- **Controller**: [AdminCapabilitiesController.java](../../src/main/java/com/dts/identity/controller/AdminCapabilitiesController.java)
- **Auth**: Yêu cầu `Authorization: Bearer <access_token>` (mở cho mọi actor đã xác thực tại `SecurityConfig`, **không** yêu cầu sẵn `ROLE_ADMIN` ở filter để trả về `canEnterAdmin = false` nếu không có quyền). Tài khoản trong DB bắt buộc phải `ACTIVE` và chưa soft-delete.
- **Cơ chế chống leo thang đặc quyền**: Quyền hiệu lực là **phần giao (intersection)** giữa quyền thực tế đang active trong DB và claims trong JWT hiện tại (`ROLE_*`, `PERM_*`).
- **Response (`200 OK`, `Cache-Control: no-store`)**: `ApiResponse<Grant>` gồm:
  - `actorId` (UUID string), `canEnterAdmin` (boolean)
  - `verifiedAt`, `expiresAt` (ISO-8601)
  - `pages`: `Map<String, Boolean>` cho 25 màn hình Admin Portal (`dashboard`, `questions`, `chapters`, `programs`, `traffic-signs`, `memory-tips`, `practice-exam-sets`, `exams`, `exam-structures`, `exam-criteria`, `exam-rules`, `exam-sessions`, `simulation-scenarios`, `simulation-exam-sets`, `simulation-settings`, `simulation-guide`, `media`, `content-releases`, `reports`, `system-monitoring`, `integrations`, `audit-logs`, `users`, `roles`, `settings`)
  - `resources`: Danh sách 30 tài nguyên cùng danh sách action được phép và `scopeLabel: "GLOBAL"`.

---

## 2. `GET /api/v1/admin/operations/identity-status`

- **Controller**: [AdminOperationalStatusController.java](../../src/main/java/com/dts/identity/controller/AdminOperationalStatusController.java)
- **Auth**: `@PreAuthorize("hasAuthority('ROLE_ADMIN') and hasAuthority('PERM_system-status:read')")` (cấp ở `V17`).
- **Logic**: Chạy `SELECT 1` bằng `JdbcTemplate` để xác nhận kết nối đọc PostgreSQL của `dts-identity`.
- **Response (`200 OK`, `Cache-Control: no-store`)**: Trả JSON object trực tiếp (không bọc `ApiResponse`):
  ```json
  {
    "sourceService": "dts-identity",
    "asOf": "2026-11-30T08:00:00Z",
    "dataStatus": "PARTIAL",
    "databaseRead": "READY",
    "authAndTokenIssuance": "NOT_CHECKED",
    "warnings": [
      "Database connectivity alone does not establish gateway or token issuance availability"
    ]
  }
  ```

---

## 3. `GET /api/v1/admin/analytics/users-summary`

- **Controller**: [AdminUsersSummaryController.java](../../src/main/java/com/dts/identity/controller/AdminUsersSummaryController.java)
- **Auth**: `@PreAuthorize("hasAuthority('ROLE_ADMIN') and hasAuthority('PERM_reports:read')")` (cấp ở `V15`).
- **Query params**: `from` (ISO-8601 `Instant`, mặc định `to - 30 ngày`), `to` (ISO-8601 `Instant`, mặc định `now`, tối đa khoảng 366 ngày).
- **Response (`200 OK`, `Cache-Control: no-store`)**: Trả JSON object trực tiếp (không bọc `ApiResponse`) với `sourceService: "dts-identity"`, `dataStatus: "READY"`, `accountsByStatus`, `accountsByRole`, `uniqueSignedInAccounts`, `activeLearners: null`, và `warnings`.
