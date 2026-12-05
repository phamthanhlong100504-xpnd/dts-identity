INSERT INTO permissions (id,name,display_name,resource) VALUES
    (gen_random_uuid(),'learning-results:reconcile','Đối soát kết quả học tập qua backend','learning-results'),
    (gen_random_uuid(),'learning-executions:start','Mở phiên luyện đã khóa qua backend','learning-executions')
ON CONFLICT (name) WHERE deleted_at IS NULL DO NOTHING;

INSERT INTO roles (id,name)
VALUES (gen_random_uuid(),'ROLE_LEARNING_SERVICE')
ON CONFLICT (name) DO NOTHING;

INSERT INTO role_permissions (role_id,permission_id)
SELECT r.id,p.id FROM roles r JOIN permissions p ON p.deleted_at IS NULL
WHERE r.name='ROLE_LEARNING_SERVICE' AND r.deleted_at IS NULL
  AND p.name IN ('learning-results:reconcile','learning-executions:start')
ON CONFLICT (role_id,permission_id) DO NOTHING;
