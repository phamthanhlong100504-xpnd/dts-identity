# 04 — Tối ưu & Củng cố Database (`V18` Migration)

- **Mức độ**: `MEDIUM`
- **File liên quan**:
  - `src/main/resources/db/migration/` (tạo mới `V18__harden_identity_indexes.sql`)
  - `src/main/java/com/dts/identity/entity/OutboxEvent.java`, `Role.java`, `Permission.java`
  - `src/main/java/com/dts/identity/config/SchedulerConfig.java`
  - `src/main/resources/application.yml`

## Các đầu việc cần làm sau
1. **Migration `V18`**:
   - Chuyển `uq_roles_name` thành partial unique index (`WHERE deleted_at IS NULL`) giống `users` và `permissions` để tạo lại được role cùng tên sau khi xóa mềm.
   - Bổ sung index trên `refresh_tokens(expires_at)` và `verification_codes(expires_at)` phục vụ job dọn dẹp.
2. **Đồng bộ Hibernate `validate` với Flyway**:
   - Gỡ bỏ `@Index` trùng lặp trên `OutboxEvent.java` (đã có ở `V3`) và `unique = true` trên `@Column` của `Role`/`Permission` (đã có partial index ở Flyway), sau đó chuyển `spring.jpa.hibernate.ddl-auto` mặc định về `validate`.
3. **Mở rộng dọn dẹp dữ liệu cũ (`SchedulerConfig`)**:
   - Xóa thêm `refresh_tokens` đã hết hạn tự nhiên quá 7 ngày (kể cả chưa bị revoke) và `verification_codes` đã hết hạn/đã dùng quá 24 giờ.
4. **Tối ưu N+1 Query**:
   - Thay vòng lặp gọi `rolePermissionRepository.findByRoleId(...)` trong `AuthService.getUserPermissions`, `UserService.getUserRoles`, `UserService.listRoles` bằng 1 lần query `findByRoleIdIn(...)`.
